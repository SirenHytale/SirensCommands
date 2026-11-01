package plugin.siren.Events;

import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.universe.world.events.AllWorldsLoadedEvent;
import plugin.siren.Utils.SirensCmdUpdateChecker;

import java.util.concurrent.TimeUnit;

/**
 * Starts the recurring update check once the server is fully up.
 *
 * <p>Scheduled here rather than run during setup so the HTTP fetch never sits
 * on the boot path - a slow or unreachable API must not delay the server
 * coming up. {@code checkAndLog} catches everything internally, because an
 * exception escaping into {@code scheduleAtFixedRate} would silently cancel
 * every future run.</p>
 */
public class AllWorldsLoadedEventSC {

    /** First check shortly after boot, then hourly. */
    private static final long INITIAL_DELAY_SECONDS = 3;
    private static final long INTERVAL_SECONDS = 60 * 60;

    public static void onAllWorldsLoaded(AllWorldsLoadedEvent event){
        HytaleServer.SCHEDULED_EXECUTOR.scheduleAtFixedRate(
                SirensCmdUpdateChecker::checkAndLog,
                INITIAL_DELAY_SECONDS, INTERVAL_SECONDS, TimeUnit.SECONDS);
    }
}
