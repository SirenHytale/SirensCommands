package plugin.siren.Utils;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-player command cooldowns, namespaced by key so {@code /rtp} and each kit
 * keep their own clocks.
 *
 * <p>In memory only. A restart clearing every cooldown is harmless - it costs a
 * player one free random teleport at most - and it keeps cooldowns off the
 * persistence path entirely.</p>
 */
public final class Cooldowns {

    /** {@code key -> (player -> when the cooldown ends)}. */
    private static final Map<String, Map<UUID, Long>> COOLDOWNS = new ConcurrentHashMap<>();

    private Cooldowns(){
    }

    /**
     * How much longer this player must wait.
     *
     * @param key    The cooldown namespace, e.g. {@code "rtp"}.
     * @param player The player.
     * @return the remaining time in milliseconds, or {@code 0} if they may go
     *         now.
     */
    public static long remaining(@Nonnull String key, @Nonnull UUID player){
        Map<UUID, Long> byPlayer = COOLDOWNS.get(key);
        if(byPlayer == null){
            return 0L;
        }

        Long until = byPlayer.get(player);
        if(until == null){
            return 0L;
        }

        long remaining = until - System.currentTimeMillis();
        if(remaining <= 0L){
            byPlayer.remove(player, until);
            return 0L;
        }
        return remaining;
    }

    /**
     * Starts a cooldown.
     *
     * @param key     The cooldown namespace.
     * @param player  The player.
     * @param seconds How long. Zero or less clears any existing cooldown rather
     *                than setting one in the past.
     */
    public static void set(@Nonnull String key, @Nonnull UUID player, int seconds){
        Map<UUID, Long> byPlayer = COOLDOWNS.computeIfAbsent(key, k -> new ConcurrentHashMap<>());
        if(seconds <= 0){
            byPlayer.remove(player);
            return;
        }
        byPlayer.put(player, System.currentTimeMillis() + (seconds * 1000L));
    }

    /**
     * Forgets a departing player's cooldowns across every namespace.
     *
     * @param player The departing player.
     */
    public static void clear(@Nonnull UUID player){
        for(Map<UUID, Long> byPlayer : COOLDOWNS.values()){
            byPlayer.remove(player);
        }
    }
}
