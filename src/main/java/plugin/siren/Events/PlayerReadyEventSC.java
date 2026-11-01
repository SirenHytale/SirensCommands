package plugin.siren.Events;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.event.events.player.PlayerReadyEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.ECS.Components.SirenPlayerComponent;
import plugin.siren.SirensCommands;
import plugin.siren.Commands.Util.GodCmd;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.MailManager;
import plugin.siren.Utils.NickManager;
import plugin.siren.Utils.MessageManager;
import plugin.siren.Utils.PlayerIndex;
import plugin.siren.Utils.SirensCmdUpdateChecker;
import plugin.siren.Utils.Text;

import java.util.UUID;

/**
 * Everything that happens when a player arrives: their record in the index,
 * their persisted preferences mirrored into the live caches, and the greetings
 * they are owed - MOTD, waiting mail, and (for an admin) the update notice.
 *
 * <p>{@link PlayerReadyEvent} fires again after every world transfer, not just
 * on login - the engine dispatches it whenever the client reports ready, with
 * a ready id that counts up per session. All of this is per-SESSION work, so
 * anything past the first ready returns immediately; without that gate the
 * MOTD would replay on every world change.</p>
 */
public class PlayerReadyEventSC {

    public static void onPlayerReadyEvent(PlayerReadyEvent event){
        if(event.getReadyId() != 0){
            return;
        }

        World world = event.getPlayer().getWorld();
        if (world == null){
            SirensCommands.LOGGER.atSevere().log("A player had no world inside PlayerReadyEvent : PlayerReadyEventSC");
            return;
        }

        world.execute(() -> {
            Ref<EntityStore> ref = event.getPlayerRef();
            if(!ref.isValid()){
                return;
            }
            Store<EntityStore> store = ref.getStore();

            // ensureAndGetComponent rather than putComponent: this one is
            // persisted, so replacing it wholesale would wipe a returning
            // player's homes on every login.
            SirenPlayerComponent siren = store.ensureAndGetComponent(ref, SirenPlayerComponent.getComponentType());

            PlayerRef playerRef = store.getComponent(ref, PlayerRef.getComponentType());
            if(playerRef == null){
                return;
            }
            UUID uuid = playerRef.getUuid();
            if(uuid == null){
                return;
            }

            PlayerIndex.onJoin(uuid, playerRef.getUsername());
            AfkManager.markActive(uuid);

            // Mirror the persisted preferences into the live caches, so
            // chat and messaging never have to read a component off
            // another world's thread - PlayerChatEvent in particular is
            // async and has no world thread of its own.
            if(siren != null){
                MessageManager.load(uuid, siren.acceptsMessages(), siren.hasSocialSpy(), siren.getIgnored());

                // The send-time ignore check only protects ONLINE recipients -
                // mail that arrived while this player was offline was never
                // checked. Apply their ignore list now, before the mail notice.
                MailManager.purgeIgnored(uuid, siren.getIgnored());

                NickManager.cache(uuid, siren.getNickname());
                if(siren.getNickname() != null){
                    NickManager.applyDisplayName(store, ref, siren.getNickname());
                }

                // The Invulnerable component is engine-owned and not
                // persisted, so god mode has to be re-applied from the
                // flag that is.
                if(siren.hasGod()){
                    GodCmd.apply(store, ref, true);
                }
            }

            sendMotd(playerRef);
            sendMailNotice(playerRef, uuid);
            SirensCmdUpdateChecker.notifyAdmin(playerRef);
        });
    }

    /**
     * Shows the configured message of the day, if the owner configured one and
     * left the on-join display enabled.
     *
     * <p>Silent when no lines are configured. A server that has not written a
     * MOTD should not greet its players with an empty header.</p>
     *
     * @param playerRef The joining player.
     */
    private static void sendMotd(PlayerRef playerRef){
        var config = SirensCommands.getConfig();
        if(!config.isMotdShowOnJoin()){
            return;
        }

        String[] lines = config.getMotdLines();
        if(lines.length == 0){
            return;
        }

        playerRef.sendMessage(Text.header("server.commands.sirenscommands.motd.header"));
        for(String line : lines){
            playerRef.sendMessage(Message.raw(line).color(Text.ACCENT));
        }
    }

    /**
     * Tells a joining player they have unread mail.
     *
     * <p>The whole point of mail is reaching somebody who was not here, so the
     * moment they arrive is the moment it has to be delivered. Only unread
     * letters are counted - a player who keeps their old mail should not be
     * nagged about it every login.</p>
     *
     * @param playerRef The joining player.
     * @param uuid      Their UUID.
     */
    private static void sendMailNotice(PlayerRef playerRef, UUID uuid){
        int unread = MailManager.countUnread(uuid);
        if(unread == 0){
            return;
        }

        playerRef.sendMessage(Message.translation("server.commands.sirenscommands.mail.waiting")
                .param("count", unread)
                .color(Text.WHISPER));
    }
}
