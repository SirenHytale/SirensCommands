package plugin.siren.Events;

import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.events.StartWorldEvent;
import plugin.siren.SirensCommands;
import plugin.siren.Utils.ChatModeration;
import plugin.siren.Utils.Config.WorldPreset;
import plugin.siren.Utils.WorldPresets;

import javax.annotation.Nonnull;

/**
 * Finishes lifting a lockdown for a world that was not loaded at the time.
 *
 * <p>{@code /lockdown} with a {@code Lockdown-World-Preset} changes every
 * loaded world and records what each had. A world that is unloaded when the
 * lockdown is lifted (one that loads on demand, say) cannot be put back then,
 * and its own saved config still holds the preset's settings. Its record is
 * kept, and this puts it back the next time the world starts.</p>
 */
public class StartWorldEventSC {

    public static void onStartWorld(@Nonnull StartWorldEvent event){
        try {
            World world = event.getWorld();
            WorldPreset snapshot = ChatModeration.pendingRestoreFor(world.getName());
            if(snapshot == null){
                return;
            }
            WorldPresets.restore(snapshot).whenComplete((restored, failure) -> {
                if(failure == null && Boolean.TRUE.equals(restored)){
                    ChatModeration.forgetLockdownBaseline(snapshot);
                    SirensCommands.LOGGER.atInfo().log("Put back the settings the last lockdown changed in world "
                            + world.getName());
                }else if(failure != null){
                    SirensCommands.LOGGER.atWarning().withCause(failure)
                            .log("Could not put back the lockdown settings in world " + world.getName());
                }
            });
        } catch(RuntimeException e){
            SirensCommands.LOGGER.atWarning().withCause(e).log("Lockdown restore check failed for a starting world");
        }
    }
}
