package plugin.siren.Utils;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Teleports that have been agreed to but have not happened yet, because the
 * server is making the player stand still first.
 *
 * <p>Only used when {@code Tpa-Warmup-Seconds} is above zero. The warmup is a
 * PvP courtesy - it stops a losing fight being escaped with an instant
 * teleport - so it cancels if the player moves or takes damage, which are
 * exactly the two things somebody escaping a fight would be doing.</p>
 *
 * <p>Ticked by {@link plugin.siren.ECS.Systems.SirenActivitySystem}, canceled
 * by {@link plugin.siren.ECS.Systems.SirenWarmupDamageSystem}.</p>
 */
public final class WarmupManager {

    /**
     * One teleport waiting out its warmup.
     */
    public static final class Warmup {
        @Nonnull
        private final UUID destination;
        @Nonnull
        private final String destinationName;
        private final long readyAtMillis;
        private final double startX;
        private final double startY;
        private final double startZ;

        Warmup(@Nonnull UUID destination, @Nonnull String destinationName, long readyAtMillis,
               double startX, double startY, double startZ){
            this.destination = destination;
            this.destinationName = destinationName;
            this.readyAtMillis = readyAtMillis;
            this.startX = startX;
            this.startY = startY;
            this.startZ = startZ;
        }

        @Nonnull
        public UUID getDestination(){
            return destination;
        }

        @Nonnull
        public String getDestinationName(){
            return destinationName;
        }

        public boolean isReady(){
            return System.currentTimeMillis() >= readyAtMillis;
        }

        /**
         * Whether the player has left the spot they started warming up on.
         *
         * <p>Half a block of tolerance, because standing still in this engine
         * still produces sub-block drift and a warmup that canceled on that
         * would never complete.</p>
         *
         * @param x Their current X.
         * @param y Their current Y.
         * @param z Their current Z.
         * @return {@code true} if they have moved far enough to count.
         */
        public boolean hasMoved(double x, double y, double z){
            double dx = x - startX;
            double dy = y - startY;
            double dz = z - startZ;
            return (dx * dx) + (dy * dy) + (dz * dz) > 0.25;
        }
    }

    /** mover -> the teleport they are waiting on. */
    private static final Map<UUID, Warmup> PENDING = new ConcurrentHashMap<>();

    private WarmupManager(){
    }

    /**
     * Starts a warmup.
     *
     * @param mover           The player who will be teleported.
     * @param destination     The player they will be teleported to.
     * @param destinationName That player's name, for the messages.
     * @param seconds         How long they must stand still.
     * @param x               Their current X.
     * @param y               Their current Y.
     * @param z               Their current Z.
     */
    public static void start(@Nonnull UUID mover, @Nonnull UUID destination, @Nonnull String destinationName,
                             int seconds, double x, double y, double z){
        PENDING.put(mover, new Warmup(destination, destinationName,
                System.currentTimeMillis() + (seconds * 1000L), x, y, z));
    }

    /**
     * @param mover The player to check.
     * @return their pending warmup, or {@code null} if they have none.
     */
    @Nullable
    public static Warmup peek(@Nonnull UUID mover){
        return PENDING.get(mover);
    }

    /**
     * Cancels a pending warmup.
     *
     * @param mover The player.
     * @return the canceled warmup, or {@code null} if they had none.
     */
    @Nullable
    public static Warmup cancel(@Nonnull UUID mover){
        return PENDING.remove(mover);
    }
}
