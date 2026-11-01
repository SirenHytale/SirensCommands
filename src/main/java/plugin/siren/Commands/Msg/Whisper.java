package plugin.siren.Commands.Msg;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.MessageManager;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.UUID;

/**
 * The delivery half of private messaging, shared by {@code /msg} and
 * {@code /r} so the two cannot drift in how a message looks or who gets to
 * see it.
 *
 * <p>Nothing here touches an entity component, so no world-thread hop is
 * needed: {@link PlayerRef#sendMessage} writes a packet directly, and every
 * preference this consults is read from {@link MessageManager}'s live cache.</p>
 */
public final class Whisper {

    private Whisper(){
    }

    /**
     * Delivers one private message, with all the refusals it might run into.
     *
     * @param context     The command context, used for the sender's own copy
     *                    and for any failure message.
     * @param sender      The sending player.
     * @param recipient   The receiving player.
     * @param body        What they wrote.
     * @return {@code true} if the message was delivered.
     */
    public static boolean deliver(@Nonnull CommandContext context, @Nonnull PlayerRef sender,
                                  @Nonnull PlayerRef recipient, @Nonnull String body){
        UUID senderUuid = sender.getUuid();
        UUID recipientUuid = recipient.getUuid();
        if(senderUuid == null || recipientUuid == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.msg.failed"));
            return false;
        }

        if(senderUuid.equals(recipientUuid)){
            context.sendMessage(Text.error("server.commands.sirenscommands.msg.self"));
            return false;
        }

        if(body.isBlank()){
            context.sendMessage(Text.error("server.commands.sirenscommands.msg.empty"));
            return false;
        }

        // Staff bypass the refusal, otherwise a player could shut out the only
        // people able to help them.
        boolean bypass = sender.hasPermission("sirenscommands.msg.bypass");
        if(!MessageManager.acceptsMessages(recipientUuid) && !bypass){
            context.sendMessage(Message.translation("server.commands.sirenscommands.msg.refused")
                    .param("username", recipient.getUsername())
                    .color(Text.ERROR));
            return false;
        }

        // An ignore covers private messages as well as public chat - otherwise
        // /msg would be the way around it. Reported with the same wording as a
        // blanket refusal on purpose: telling the sender they specifically were
        // ignored invites them to find another way to reach the person.
        if(MessageManager.isIgnoring(recipientUuid, senderUuid) && !bypass){
            context.sendMessage(Message.translation("server.commands.sirenscommands.msg.refused")
                    .param("username", recipient.getUsername())
                    .color(Text.ERROR));
            return false;
        }

        recipient.sendMessage(Message.translation("server.commands.sirenscommands.msg.incoming")
                .param("username", sender.getUsername())
                .param("message", body)
                .color(Text.WHISPER));

        context.sendMessage(Message.translation("server.commands.sirenscommands.msg.outgoing")
                .param("username", recipient.getUsername())
                .param("message", body)
                .color(Text.WHISPER));

        MessageManager.recordExchange(senderUuid, recipientUuid);
        AfkManager.markActive(senderUuid);

        // A message is a sign of life, so it also brings the sender back from
        // an automatic away state rather than leaving them listed as away
        // while they are plainly talking - announced, the same as returning
        // by moving, so the rest of the server is not left thinking they
        // are still gone.
        if(AfkManager.clearIfAutomatic(senderUuid)){
            AfkManager.announceReturn(sender);
        }

        if(AfkManager.isAfk(recipientUuid)){
            AfkManager.AfkState away = AfkManager.getState(recipientUuid);
            Message notice = away != null && away.getReason() != null
                    ? Message.translation("server.commands.sirenscommands.msg.targetAwayReason")
                            .param("username", recipient.getUsername())
                            .param("reason", away.getReason())
                    : Message.translation("server.commands.sirenscommands.msg.targetAway")
                            .param("username", recipient.getUsername());
            context.sendMessage(notice.color(Text.MUTED));
        }

        spy(senderUuid, recipientUuid, sender.getUsername(), recipient.getUsername(), body);
        return true;
    }

    /**
     * Copies the message to every watching staff member, skipping the two
     * people already holding the conversation.
     */
    private static void spy(@Nonnull UUID senderUuid, @Nonnull UUID recipientUuid,
                            @Nonnull String senderName, @Nonnull String recipientName,
                            @Nonnull String body){
        for(UUID spyUuid : MessageManager.getSpies()){
            if(spyUuid.equals(senderUuid) || spyUuid.equals(recipientUuid)){
                continue;
            }

            PlayerRef spy = Universe.get().getPlayer(spyUuid);
            if(spy == null){
                continue;
            }

            spy.sendMessage(Message.translation("server.commands.sirenscommands.socialspy.entry")
                    .param("from", senderName)
                    .param("to", recipientName)
                    .param("message", body)
                    .color(Text.MUTED));
        }
    }
}
