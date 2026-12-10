package plugin.siren.Events;

import com.hypixel.hytale.server.core.universe.world.events.AllWorldsLoadedEvent;
import plugin.siren.Utils.ModScheduler;
import plugin.siren.Utils.SirensCmdUpdateChecker;

import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Starts the recurring update check once the server is fully up.
 *
 * <p>Scheduled here rather than run during setup so the HTTP fetch never sits
 * on the boot path - a slow or unreachable API must not delay the server
 * coming up. {@code checkAndLog} catches everything internally, because an
 * exception escaping into {@code scheduleAtFixedRate} would silently cancel
 * every future run.</p>
 *
 * <p>Runs on the mod's own {@link ModScheduler} thread: Server API 0.8 removed
 * {@code HytaleServer.SCHEDULED_EXECUTOR}, and touching it now shuts the server
 * down. Only one timer is ever kept, so a second AllWorldsLoadedEvent cannot
 * stack a duplicate hourly check.</p>
 */
public class AllWorldsLoadedEventSC {

    /** First check shortly after boot, then hourly. */
    private static final long INITIAL_DELAY_SECONDS = 3;
    private static final long INTERVAL_SECONDS = 60 * 60;

    private static ScheduledFuture<?> timer;

    public static synchronized void onAllWorldsLoaded(AllWorldsLoadedEvent event){
        if(timer != null && !timer.isDone()){
            return;
        }
        timer = ModScheduler.scheduleAtFixedRate(
                SirensCmdUpdateChecker::checkAndLog,
                INITIAL_DELAY_SECONDS, INTERVAL_SECONDS, TimeUnit.SECONDS);
    }

    /** Drops the timer reference on shutdown so a reloaded plugin schedules afresh. */
    public static synchronized void reset(){
        if(timer != null){
            timer.cancel(false);
            timer = null;
        }
    }
}
