package plugin.siren.Events;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.event.events.player.PlayerChatEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.ChatModeration;
import plugin.siren.Utils.MessageManager;
import plugin.siren.Utils.NickManager;
import plugin.siren.Utils.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Everything this mod does to public chat: refuses a message the speaker is
 * not allowed to send, hides it from anyone ignoring them, and shows their
 * nickname instead of their username.
 *
 * <p><strong>Nothing here touches an entity component.</strong>
 * {@link PlayerChatEvent} is an {@code IAsyncEvent} with no guarantee it runs
 * on the speaker's world thread, so every fact it needs is read from the
 * concurrent caches in {@link MessageManager}, {@link ChatModeration} and
 * {@link NickManager} - which is why those caches exist.</p>
 */
public final class PlayerChatEventSC {

    private PlayerChatEventSC(){
    }

    public static void onPlayerChatEvent(PlayerChatEvent event){
        PlayerRef sender = event.getSender();
        UUID senderUuid = sender.getUuid();
        if(senderUuid == null){
            return;
        }

        // Talking is being present, so it clears an automatic away state the
        // same way moving does - announced the same way too.
        AfkManager.markActive(senderUuid);
        if(AfkManager.clearIfAutomatic(senderUuid)){
            AfkManager.announceReturn(sender);
        }

        if(refuse(event, sender, senderUuid)){
            return;
        }

        ChatModeration.recordSpoke(senderUuid);
        hideFromIgnorers(event, senderUuid);
        applyNickname(event);
    }

    /**
     * Blocks the message outright if the speaker is muted, chat is locked, or
     * they are talking faster than slow mode allows.
     *
     * @return {@code true} if the message was refused and nothing more should
     *         be done to it.
     */
    private static boolean refuse(PlayerChatEvent event, PlayerRef sender, UUID senderUuid){
        boolean staff = sender.hasPermission("sirenscommands.chat.bypass");

        if(ChatModeration.isMuted(senderUuid)){
            // Not bypassable by the chat permission: a muted moderator is still
            // muted, and an owner who wants them heard unmutes them.
            event.setCancelled(true);
            sender.sendMessage(Text.error("server.commands.sirenscommands.mute.youAreMuted"));
            return true;
        }

        if(ChatModeration.isChatLocked() && !staff){
            event.setCancelled(true);
            sender.sendMessage(Text.error("server.commands.sirenscommands.mutechat.locked"));
            return true;
        }

        if(!staff){
            long waiting = ChatModeration.slowModeRemaining(senderUuid);
            if(waiting > 0){
                event.setCancelled(true);
                sender.sendMessage(Message.translation("server.commands.sirenscommands.slowchat.wait")
                        .param("duration", Text.duration(waiting))
                        .color(Text.ERROR));
                return true;
            }
        }

        return false;
    }

    /**
     * Removes anyone ignoring the speaker from the message's recipients.
     *
     * <p>Trimming the target list rather than canceling means the message
     * still reaches everybody else - an ignore is one listener's choice, not a
     * veto over the conversation.</p>
     */
    private static void hideFromIgnorers(PlayerChatEvent event, UUID senderUuid){
        List<PlayerRef> targets = event.getTargets();

        List<PlayerRef> kept = new ArrayList<>(targets.size());
        boolean removedAny = false;

        for(PlayerRef target : targets){
            UUID targetUuid = target.getUuid();
            if(targetUuid != null && MessageManager.isIgnoring(targetUuid, senderUuid)){
                removedAny = true;
                continue;
            }
            kept.add(target);
        }

        // Only replace the list when something actually changed, so an
        // untouched message keeps whatever list the engine handed us.
        if(removedAny){
            event.setTargets(kept);
        }
    }

    /**
     * Re-formats the message so the speaker appears under their nickname.
     *
     * <p>Reproduces the shape of {@link PlayerChatEvent#DEFAULT_FORMATTER} -
     * same {@code server.chat.playerMessage} key, same param names - so this
     * inherits whatever styling that key already carries rather than inventing
     * its own. Only the value of {@code username} changes.</p>
     *
     * <p>The formatter is set unconditionally and resolves the nickname when it
     * runs, so a player who nicknames mid-session does not need this handler to
     * re-register.</p>
     */
    private static void applyNickname(PlayerChatEvent event){
        event.setFormatter((PlayerRef playerRef, String message) -> {
            UUID uuid = playerRef.getUuid();
            String nickname = uuid == null ? null : NickManager.getNickname(uuid);

            Object username = nickname == null
                    ? playerRef.getUsername()
                    : NickManager.render(nickname, Text.ACCENT);

            Message line = Message.translation("server.chat.playerMessage");
            if(username instanceof Message composed){
                line.param("username", composed);
            } else {
                line.param("username", (String) username);
            }
            return line.param("message", message);
        });
    }
}
