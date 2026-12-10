package plugin.siren.Utils;

import javax.annotation.Nonnull;
import java.util.concurrent.Delayed;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * The mod's one timer thread, the replacement for {@code HytaleServer.SCHEDULED_EXECUTOR}.
 *
 * <p>Server API 0.8 removed that static (a plugin that still touches it shuts the whole server down at boot): the
 * engine's scheduler is reachable only through a per-plugin {@code TaskRegistry}, and a task there may run in
 * parallel with another. This mod's callers, the update checker and HStats, make blocking HTTP calls and were written
 * against one daemon thread that runs one task at a time, so this class keeps exactly that: one daemon platform
 * thread, FIFO per due time, never two callbacks at once. Copied from Mermaids' {@code Utils/ModScheduler}.</p>
 *
 * <p>Lifecycle: {@link #open()} from {@code setup()}, {@link #shutdown()} from the end of {@code shutdown()}. The
 * engine's TaskRegistry cancels a plugin's tasks on unload; a private executor does not get that for free, so the
 * shutdown here is what stops pending tasks from calling into classes that are going away. After shutdown a
 * schedule call returns an already-cancelled future instead of throwing, because the old executor never refused a
 * task and callers (a disconnect racing /stop, say) do not catch.</p>
 */
public final class ModScheduler {

    private static ScheduledExecutorService executor;
    private static boolean closed;

    private ModScheduler(){
    }

    /** Call from {@code setup()}: lets a reloaded plugin schedule again. */
    public static synchronized void open(){
        closed = false;
    }

    /** Call last from {@code shutdown()}: drops every pending task and ends the thread. */
    public static synchronized void shutdown(){
        closed = true;
        if(executor != null){
            executor.shutdownNow();
            executor = null;
        }
    }

    private static synchronized ScheduledExecutorService executor(){
        if(closed){
            return null;
        }

        if(executor == null){
            executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
                Thread thread = new Thread(runnable, "sirenscommands-scheduler");
                thread.setDaemon(true);
                return thread;
            });
        }

        return executor;
    }

    @Nonnull
    public static ScheduledFuture<?> schedule(@Nonnull Runnable task, long delay, @Nonnull TimeUnit unit){
        ScheduledExecutorService exec = executor();
        if(exec == null){
            return Cancelled.INSTANCE;
        }

        try {
            return exec.schedule(task, delay, unit);
        } catch(RejectedExecutionException e){
            return Cancelled.INSTANCE;
        }
    }

    /** Runs {@code task} as soon as the timer thread is free (the old {@code SCHEDULED_EXECUTOR.execute}). */
    public static void execute(@Nonnull Runnable task){
        schedule(task, 0L, TimeUnit.MILLISECONDS);
    }

    @Nonnull
    public static ScheduledFuture<?> scheduleAtFixedRate(@Nonnull Runnable task, long initialDelay, long period,
                                                         @Nonnull TimeUnit unit){
        ScheduledExecutorService exec = executor();
        if(exec == null){
            return Cancelled.INSTANCE;
        }

        try {
            return exec.scheduleAtFixedRate(task, initialDelay, period, unit);
        } catch(RejectedExecutionException e){
            return Cancelled.INSTANCE;
        }
    }

    @Nonnull
    public static ScheduledFuture<?> scheduleWithFixedDelay(@Nonnull Runnable task, long initialDelay, long delay,
                                                            @Nonnull TimeUnit unit){
        ScheduledExecutorService exec = executor();
        if(exec == null){
            return Cancelled.INSTANCE;
        }

        try {
            return exec.scheduleWithFixedDelay(task, initialDelay, delay, unit);
        } catch(RejectedExecutionException e){
            return Cancelled.INSTANCE;
        }
    }

    /** What a schedule call returns once the scheduler is shut down: cancelled, done, never runs. */
    private static final class Cancelled implements ScheduledFuture<Object> {
        static final Cancelled INSTANCE = new Cancelled();

        @Override
        public long getDelay(@Nonnull TimeUnit unit){
            return 0L;
        }

        @Override
        public int compareTo(@Nonnull Delayed other){
            return 0;
        }

        @Override
        public boolean cancel(boolean mayInterruptIfRunning){
            return false;
        }

        @Override
        public boolean isCancelled(){
            return true;
        }

        @Override
        public boolean isDone(){
            return true;
        }

        @Override
        public Object get(){
            throw new java.util.concurrent.CancellationException();
        }

        @Override
        public Object get(long timeout, @Nonnull TimeUnit unit){
            throw new java.util.concurrent.CancellationException();
        }
    }
}
