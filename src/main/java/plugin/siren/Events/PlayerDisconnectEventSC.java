package plugin.siren.Events;

import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.ChatModeration;
import plugin.siren.Utils.NickManager;
import plugin.siren.Utils.Cooldowns;
import plugin.siren.Utils.MessageManager;
import plugin.siren.Utils.PlayerIndex;
import plugin.siren.Utils.TpaManager;

import java.util.UUID;

/**
 * Tears down everything this mod holds in memory for a departing player, and
 * commits their playtime.
 *
 * <p>No entity components are touched here. By the time a disconnect fires the
 * player's entity may already be on its way out of the store, so anything that
 * has to be written is written through the in-memory index instead - which is
 * exactly why playtime lives there rather than on the component.</p>
 */
public class PlayerDisconnectEventSC {

    public static void onPlayerDisconnect(PlayerDisconnectEvent event){
        UUID uuid = event.getPlayerRef().getUuid();
        if(uuid == null){
            return;
        }

        // Playtime first: the rest is cleanup, and a throw in cleanup should
        // not be what costs somebody their session.
        PlayerIndex.onLeave(uuid);

        AfkManager.clear(uuid);
        MessageManager.clear(uuid);
        NickManager.clear(uuid);
        // Their slow-mode clock only, not their mute - a mute a
        // relog clears would not be a moderation tool.
        ChatModeration.clearSession(uuid);
        TpaManager.clear(uuid);
        Cooldowns.clear(uuid);
    }
}
