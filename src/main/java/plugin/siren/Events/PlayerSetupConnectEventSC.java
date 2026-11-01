package plugin.siren.Events;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.event.events.player.PlayerSetupConnectEvent;
import com.hypixel.hytale.server.core.permissions.PermissionsModule;
import plugin.siren.Utils.ChatModeration;

import java.util.UUID;

/**
 * Turns arriving players away while the server is locked down.
 *
 * <p>{@link PlayerSetupConnectEvent} is the cancellable one - it fires before
 * the player has an entity, which is exactly what a join refusal needs, and it
 * carries a disconnect reason the client shows.</p>
 *
 * <p>Permissions are checked through {@link PermissionsModule} by UUID rather
 * than through a {@code PlayerRef}, because at this point in the connection
 * there is no player entity to hold one.</p>
 */
public final class PlayerSetupConnectEventSC {

    /** Who may still get in while the doors are shut. */
    private static final String BYPASS_PERMISSION = "sirenscommands.lockdown.bypass";

    private PlayerSetupConnectEventSC(){
    }

    public static void onPlayerSetupConnect(PlayerSetupConnectEvent event){
        if(!ChatModeration.isLockdown()){
            return;
        }

        UUID uuid = event.getUuid();
        if(uuid != null && PermissionsModule.get().hasPermission(uuid, BYPASS_PERMISSION)){
            return;
        }

        // A reason, so the client shows "closed for maintenance" rather than
        // the engine's generic setup-refused string - the difference between a player
        // waiting and a player filing a bug report.
        event.setReason(Message.translation("server.commands.sirenscommands.lockdown.refused"));
        event.setCancelled(true);
    }
}
