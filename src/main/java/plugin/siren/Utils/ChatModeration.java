package plugin.siren.Utils;

import com.hypixel.hytale.server.core.util.Config;
import plugin.siren.Utils.Data.ModerationData;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Text-chat moderation: who is muted, whether chat is locked, and how fast
 * players may talk.
 *
 * <p>Vanilla's {@code /mute} is voice-only and lives under {@code /voice}, so
 * none of this exists in the engine.</p>
 *
 * <p>Everything readable from chat is held in plain concurrent structures,
 * because {@code PlayerChatEvent} is an async event with no guarantee it runs
 * on the speaker's world thread - a component read from there would be
 * unsafe.</p>
 */
public final class ChatModeration {

    private static final Set<UUID> MUTED = ConcurrentHashMap.newKeySet();
    /** speaker -> when they last got a message through, for slow mode. */
    private static final Map<UUID, Long> LAST_SPOKE = new ConcurrentHashMap<>();

    private static volatile boolean chatLocked = false;
    private static volatile int slowChatSeconds = 0;
    private static volatile boolean lockdown = false;

    @Nullable
    private static Config<ModerationData> dataFile;

    private ChatModeration(){
    }

    /**
     * Loads persisted moderation state. Called once, during setup.
     *
     * @param file The backing config file.
     */
    public static void init(@Nonnull Config<ModerationData> file){
        dataFile = file;
        MUTED.clear();

        ModerationData data = file.get();
        for(String raw : data.getMuted()){
            if(raw == null || raw.isEmpty()){
                continue;
            }
            try {
                MUTED.add(UUID.fromString(raw));
            } catch(IllegalArgumentException e){
                // A corrupt row costs one mute, not the whole file.
            }
        }

        chatLocked = data.isChatLocked();
        slowChatSeconds = Math.max(0, data.getSlowChatSeconds());
        lockdown = data.isLockdown();
    }

    // --- Per-player mutes --------------------------------------------------

    public static boolean isMuted(@Nonnull UUID player){
        return MUTED.contains(player);
    }

    /**
     * Mutes or unmutes one player.
     *
     * @param player The player.
     * @param muted  Their new state.
     * @return {@code true} if this actually changed anything.
     */
    public static boolean setMuted(@Nonnull UUID player, boolean muted){
        boolean changed = muted ? MUTED.add(player) : MUTED.remove(player);
        if(changed){
            persist();
        }
        return changed;
    }

    // --- Chat lock ---------------------------------------------------------

    public static boolean isChatLocked(){
        return chatLocked;
    }

    /**
     * Flips the chat lock and reports the new state.
     *
     * <p>Synchronized rather than read-then-write in the command: two staff
     * reacting to the same raid from different world threads must not both
     * read "unlocked", both "lock", and broadcast two contradictory
     * announcements.</p>
     *
     * @return the state chat is now in.
     */
    public static synchronized boolean toggleChatLocked(){
        chatLocked = !chatLocked;
        persist();
        return chatLocked;
    }

    // --- Slow mode ---------------------------------------------------------

    /**
     * @return the required gap between messages in seconds, or {@code 0} if
     *         slow mode is off.
     */
    public static int getSlowChatSeconds(){
        return slowChatSeconds;
    }

    public static void setSlowChatSeconds(int seconds){
        slowChatSeconds = Math.max(0, seconds);
        if(slowChatSeconds == 0){
            LAST_SPOKE.clear();
        }
        persist();
    }

    /**
     * How much longer this player must wait before speaking again.
     *
     * <p>Does not record the message - see {@link #recordSpoke}. Kept separate
     * so a message that gets rejected for some other reason does not start the
     * speaker's slow-mode clock.</p>
     *
     * @param player The speaker.
     * @return the remaining wait in milliseconds, or {@code 0} if they may
     *         speak.
     */
    public static long slowModeRemaining(@Nonnull UUID player){
        if(slowChatSeconds <= 0){
            return 0L;
        }

        Long last = LAST_SPOKE.get(player);
        if(last == null){
            return 0L;
        }

        long elapsed = System.currentTimeMillis() - last;
        long required = slowChatSeconds * 1000L;
        return elapsed >= required ? 0L : required - elapsed;
    }

    /**
     * Starts this player's slow-mode clock.
     *
     * @param player The speaker whose message went through.
     */
    public static void recordSpoke(@Nonnull UUID player){
        if(slowChatSeconds > 0){
            LAST_SPOKE.put(player, System.currentTimeMillis());
        }
    }

    // --- Lockdown ----------------------------------------------------------

    /**
     * @return {@code true} if the server is refusing non-staff connections.
     */
    public static boolean isLockdown(){
        return lockdown;
    }

    /**
     * Flips the lockdown and reports the new state - atomic for the same
     * reason as {@link #toggleChatLocked()}.
     *
     * @return the state the server is now in.
     */
    public static synchronized boolean toggleLockdown(){
        lockdown = !lockdown;
        persist();
        return lockdown;
    }

    // --- Housekeeping ------------------------------------------------------

    /**
     * Forgets a departing player's slow-mode clock. Their mute is NOT cleared -
     * that is the whole point of persisting it.
     *
     * @param player The departing player.
     */
    public static void clearSession(@Nonnull UUID player){
        LAST_SPOKE.remove(player);
    }

    // Synchronized: reachable from any world thread through the moderation
    // commands, and two interleaved snapshot-then-save calls could write a
    // torn file.
    private static synchronized void persist(){
        Config<ModerationData> file = dataFile;
        if(file == null){
            return;
        }

        List<String> muted = new ArrayList<>(MUTED.size());
        for(UUID uuid : MUTED){
            muted.add(uuid.toString());
        }

        ModerationData data = file.get();
        data.setMuted(muted.toArray(String[]::new));
        data.setChatLocked(chatLocked);
        data.setSlowChatSeconds(slowChatSeconds);
        data.setLockdown(lockdown);
        file.save();
    }
}
