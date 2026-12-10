package plugin.siren.Utils;

import plugin.siren.Utils.Config.WorldPreset;

import com.hypixel.hytale.server.core.util.Config;
import plugin.siren.Utils.Data.ModerationData;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import plugin.siren.SirensCommands;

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
    /** lower-cased world name -> that world's settings from before /lockdown applied its preset. */
    private static final Map<String, WorldPreset> LOCKDOWN_BASELINE = new ConcurrentHashMap<>();
    /** The preset /lockdown applied, or empty when it applied none. */
    private static volatile String lockdownPreset = "";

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

        LOCKDOWN_BASELINE.clear();
        for(WorldPreset entry : data.getLockdownBaseline()){
            if(entry != null && entry.getName() != null && !entry.getName().isBlank()){
                LOCKDOWN_BASELINE.put(entry.getName().toLowerCase(Locale.ROOT), entry);
            }
        }
        lockdownPreset = data.getLockdownPreset();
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

    /** @return the preset the current lockdown applied, or empty. */
    @Nonnull
    public static String getLockdownPreset(){
        return lockdownPreset;
    }

    /**
     * Notes which preset the current lockdown applied. Ignored if the
     * lockdown was lifted in the meantime (two quick /lockdown calls).
     */
    public static synchronized void setLockdownPreset(@Nonnull String name){
        if(!lockdown){
            return;
        }
        lockdownPreset = name;
        persist();
    }

    /**
     * Remembers one world's settings from before the lockdown preset changed
     * them. The FIRST record for a world wins: if a lockdown is applied again
     * before it is lifted, the world's settings are already the preset's, and
     * recording those would lose the real ones.
     *
     * <p>The preset is applied on each world's own thread, so this can run
     * after the lockdown was already lifted again (a second /lockdown typed
     * before the worlds caught up). Then nothing is recorded and the caller
     * must put the world back itself; checked under the same lock as
     * {@link #lockdownBaseline()}, so a record can never land after the
     * baseline was taken and be stranded.</p>
     *
     * @param snapshot The world's previous values, {@code Name} = the world.
     * @return {@code false} if the server is no longer locked down: restore
     *         {@code snapshot} now instead.
     */
    public static synchronized boolean recordLockdownBaseline(@Nonnull WorldPreset snapshot){
        if(!lockdown){
            return false;
        }
        String world = snapshot.getName();
        if(world == null || world.isBlank()){
            return true;
        }
        if(LOCKDOWN_BASELINE.putIfAbsent(world.toLowerCase(Locale.ROOT), snapshot) == null){
            persist();
        }
        return true;
    }

    /**
     * Ends the lockdown's preset bookkeeping and hands back every recorded
     * world, for lifting a lockdown. The entries are NOT forgotten here: each
     * stays saved until {@link #forgetLockdownBaseline} confirms its world was
     * put back, so a world that is not loaded at that moment is restored when
     * it next starts ({@link #pendingRestoreFor}) instead of keeping the
     * preset's settings with nothing on record.
     */
    @Nonnull
    public static synchronized List<WorldPreset> lockdownBaseline(){
        List<WorldPreset> recorded = new ArrayList<>(LOCKDOWN_BASELINE.values());
        lockdownPreset = "";
        persist();
        return recorded;
    }

    /**
     * Drops one world's record once its settings are back. Removes only that
     * exact record, so a newer one for the same world is never lost.
     */
    public static synchronized void forgetLockdownBaseline(@Nonnull WorldPreset snapshot){
        String world = snapshot.getName();
        if(world != null && LOCKDOWN_BASELINE.remove(world.toLowerCase(Locale.ROOT), snapshot)){
            persist();
        }
    }

    /**
     * @return the settings a just-started world still has to get back from an
     *         earlier lockdown, or {@code null}. Always {@code null} while a
     *         lockdown is on: lifting it restores every world then.
     */
    @Nullable
    public static synchronized WorldPreset pendingRestoreFor(@Nonnull String world){
        if(lockdown){
            return null;
        }
        return LOCKDOWN_BASELINE.get(world.toLowerCase(Locale.ROOT));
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
        data.setLockdownBaseline(LOCKDOWN_BASELINE.values().toArray(WorldPreset[]::new));
        data.setLockdownPreset(lockdownPreset);
        // Config.save() encodes here but writes on a shared pool, every save
        // of this file going through the same temp file. Waiting for the
        // write keeps two saves (a lockdown records one per world within
        // milliseconds) from interleaving and landing a stale or torn copy.
        // The file is a few KB, and these calls are rare staff actions.
        try {
            file.save().get(5, TimeUnit.SECONDS);
        } catch(InterruptedException e){
            Thread.currentThread().interrupt();
        } catch(Exception e){
            SirensCommands.LOGGER.atWarning().withCause(e).log("Could not save the moderation data");
        }
    }
}
