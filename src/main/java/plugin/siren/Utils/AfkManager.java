package plugin.siren.Utils;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import plugin.siren.SirensCommands;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Who is away, why, and when each player last did something.
 *
 * <p>Hytale's protocol carries no idle signal, so "activity" here means the
 * player's position or head rotation changed since the last sample, or they ran
 * a command. That is sampled on the world thread by
 * {@link plugin.siren.ECS.Systems.SirenActivitySystem}; everything on this
 * class is a plain concurrent map so a command running on any thread can mark
 * activity without touching entity components.</p>
 *
 * <p>Head rotation counts as activity on purpose. A player standing still while
 * looking around is at their keyboard, and marking them away would be wrong in
 * the one direction players notice.</p>
 */
public final class AfkManager {

    /**
     * One player's away state.
     */
    public static final class AfkState {
        @Nullable
        private final String reason;
        private final long sinceMillis;
        private final boolean automatic;

        AfkState(@Nullable String reason, long sinceMillis, boolean automatic){
            this.reason = reason;
            this.sinceMillis = sinceMillis;
            this.automatic = automatic;
        }

        /**
         * @return why they are away, or {@code null} if they did not say.
         */
        @Nullable
        public String getReason(){
            return reason;
        }

        public long getSinceMillis(){
            return sinceMillis;
        }

        /**
         * @return {@code true} if the idle timer marked them, {@code false} if
         *         they ran {@code /afk} themselves.
         */
        public boolean isAutomatic(){
            return automatic;
        }
    }

    private static final Map<UUID, AfkState> AWAY = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_ACTIVITY = new ConcurrentHashMap<>();
    /** The last sampled position and look, packed, purely to detect change. */
    private static final Map<UUID, String> LAST_SAMPLE = new ConcurrentHashMap<>();

    private AfkManager(){
    }

    /**
     * @param player The player to check.
     * @return {@code true} if they are currently marked away.
     */
    public static boolean isAfk(@Nonnull UUID player){
        return AWAY.containsKey(player);
    }

    /**
     * @param player The player to check.
     * @return their away state, or {@code null} if they are not away.
     */
    @Nullable
    public static AfkState getState(@Nonnull UUID player){
        return AWAY.get(player);
    }

    /**
     * Marks a player away.
     *
     * <p>A player who was already away keeps their original since-timestamp -
     * correcting your reason is not coming back and leaving again, and
     * restarting the clock would make {@code /seen} under-report how long
     * they have actually been gone.</p>
     *
     * @param player    The player.
     * @param reason    Why, or {@code null} if they did not say.
     * @param automatic {@code true} if the idle timer did this rather than the
     *                  player.
     */
    public static void setAfk(@Nonnull UUID player, @Nullable String reason, boolean automatic){
        AfkState existing = AWAY.get(player);
        long since = existing != null ? existing.getSinceMillis() : System.currentTimeMillis();
        AWAY.put(player, new AfkState(reason, since, automatic));
    }

    /**
     * Clears a player's away state.
     *
     * @param player The player.
     * @return the state they were in, or {@code null} if they were not away.
     */
    @Nullable
    public static AfkState clearAfk(@Nonnull UUID player){
        return AWAY.remove(player);
    }

    /**
     * Stamps a player as having just done something. Called by every command
     * this mod registers, and by the activity system when it sees them move.
     *
     * @param player The player.
     */
    public static void markActive(@Nonnull UUID player){
        LAST_ACTIVITY.put(player, System.currentTimeMillis());
    }

    /**
     * Clears an AUTOMATIC away state, leaving a manual {@code /afk} alone -
     * somebody who said they were leaving has not come back just because a
     * key was touched; they clear it themselves.
     *
     * @param player The player who just showed a sign of life.
     * @return {@code true} if an automatic away state was cleared.
     */
    public static boolean clearIfAutomatic(@Nonnull UUID player){
        AfkState state = AWAY.get(player);
        if(state != null && state.isAutomatic()){
            return AWAY.remove(player, state);
        }
        return false;
    }

    /**
     * Tells everyone ELSE that a player is back, if the owner left AFK
     * announcements on. The player already knows - talking is what brought
     * them back - so they are skipped rather than told about themselves.
     *
     * @param player The player who returned.
     */
    public static void announceReturn(@Nonnull PlayerRef player){
        if(!SirensCommands.getConfig().isAfkBroadcast()){
            return;
        }

        UUID self = player.getUuid();
        Message message = Message.translation("server.commands.sirenscommands.afk.returned")
                .param("username", player.getUsername())
                .color(Text.MUTED);

        for(PlayerRef online : Universe.get().getPlayers()){
            if(self != null && self.equals(online.getUuid())){
                continue;
            }
            online.sendMessage(message);
        }
    }

    /**
     * @param player The player.
     * @return how long they have been idle, in milliseconds. A player the
     *         index has never sampled reads as zero rather than as infinitely
     *         idle, so a fresh join is never immediately kicked.
     */
    public static long getIdleMillis(@Nonnull UUID player){
        Long last = LAST_ACTIVITY.get(player);
        if(last == null){
            LAST_ACTIVITY.put(player, System.currentTimeMillis());
            return 0L;
        }
        return Math.max(0L, System.currentTimeMillis() - last);
    }

    /**
     * Compares this tick's position and look against the last one and stamps
     * activity if anything moved.
     *
     * <p>Coordinates are quantized to a tenth of a block and angles to a
     * degree before comparison. Raw floats jitter by fractions the player never
     * asked for - without quantizing, nobody would ever be idle.</p>
     *
     * @param player The player being sampled.
     * @param x      Their world X.
     * @param y      Their world Y.
     * @param z      Their world Z.
     * @param pitch  Their head pitch.
     * @param yaw    Their head yaw.
     * @return {@code true} if they had moved since the previous sample.
     */
    public static boolean sample(@Nonnull UUID player, double x, double y, double z, float pitch, float yaw){
        String sample = Math.round(x * 10.0) + ":" + Math.round(y * 10.0) + ":" + Math.round(z * 10.0)
                + ":" + Math.round(pitch) + ":" + Math.round(yaw);

        String previous = LAST_SAMPLE.put(player, sample);
        if(previous == null){
            // First sight of this player - treat as active so they start their
            // session with a full idle allowance.
            markActive(player);
            return true;
        }

        if(!previous.equals(sample)){
            markActive(player);
            return true;
        }
        return false;
    }

    /**
     * Forgets a departing player entirely.
     *
     * @param player The departing player.
     */
    public static void clear(@Nonnull UUID player){
        AWAY.remove(player);
        LAST_ACTIVITY.remove(player);
        LAST_SAMPLE.remove(player);
    }
}
