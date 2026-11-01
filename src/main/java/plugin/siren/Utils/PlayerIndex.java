package plugin.siren.Utils;

import com.hypixel.hytale.server.core.util.Config;
import plugin.siren.SirensCommands;
import plugin.siren.Utils.Data.PlayerIndexData;
import plugin.siren.Utils.Data.PlayerRecord;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The server's memory of who has played here: first join, last seen, and total
 * playtime, for online and offline players alike.
 *
 * <p>This exists because an entity component cannot answer
 * {@code /seen <someone who logged off yesterday>}. The live authoritative copy
 * is in memory here; {@link PlayerIndexData} is only its backing file.</p>
 *
 * <p>Playtime accrues by flushing, not by timing on disconnect. Every flush
 * adds the wall-clock time since that player's previous flush and moves their
 * marker forward, so a server that crashes loses at most one flush interval
 * rather than a whole session. It also means there is no disconnect race to get
 * wrong - the flush runs on the world thread from
 * {@link plugin.siren.ECS.Systems.SirenActivitySystem}, where the player is by
 * definition still present.</p>
 */
public final class PlayerIndex {

    /**
     * The file is rewritten at most this often. Playtime itself is exact in
     * memory; this only bounds how much a hard crash can lose.
     */
    private static final long SAVE_INTERVAL_MILLIS = 60_000L;

    private static final Map<UUID, PlayerRecord> BY_UUID = new ConcurrentHashMap<>();
    private static final Map<String, UUID> BY_NAME = new ConcurrentHashMap<>();
    /** When each online player's playtime was last folded into their record. */
    private static final Map<UUID, Long> LAST_FLUSH = new ConcurrentHashMap<>();

    @Nullable
    private static Config<PlayerIndexData> dataFile;
    private static volatile boolean dirty = false;
    private static volatile long lastSaveMillis = 0L;

    private PlayerIndex(){
    }

    /**
     * Loads the persisted index into memory. Called once, during plugin setup.
     *
     * @param file The backing config file.
     */
    public static void init(@Nonnull Config<PlayerIndexData> file){
        dataFile = file;
        BY_UUID.clear();
        BY_NAME.clear();

        for(PlayerRecord record : file.get().getPlayers()){
            if(record == null || record.getUuid() == null || record.getUsername() == null){
                continue;
            }
            try {
                UUID uuid = UUID.fromString(record.getUuid());
                BY_UUID.put(uuid, record);
                BY_NAME.put(record.getUsername().toLowerCase(Locale.ROOT), uuid);
            } catch(IllegalArgumentException e){
                // A hand-edited or corrupt entry should not sink the whole
                // index - drop the row and keep the rest.
                SirensCommands.LOGGER.atWarning().log("Skipped a player index entry with an unreadable UUID: " + record.getUuid());
            }
        }

        lastSaveMillis = System.currentTimeMillis();
    }

    /**
     * Records that a player has joined, creating their record on first sight
     * and refreshing their name if they have renamed since.
     *
     * @param uuid     The player's UUID.
     * @param username The name they connected with.
     */
    public static void onJoin(@Nonnull UUID uuid, @Nonnull String username){
        long now = System.currentTimeMillis();

        PlayerRecord record = BY_UUID.get(uuid);
        if(record == null){
            record = new PlayerRecord(uuid.toString(), username, now);
            BY_UUID.put(uuid, record);
        } else {
            String previous = record.getUsername();
            if(previous != null && !previous.equals(username)){
                // Free the old alias so a returning player cannot be found
                // under a name that is no longer theirs.
                BY_NAME.remove(previous.toLowerCase(Locale.ROOT));
            }
            record.setUsername(username);
        }

        record.setLastSeen(now);
        BY_NAME.put(username.toLowerCase(Locale.ROOT), uuid);
        LAST_FLUSH.put(uuid, now);
        dirty = true;
    }

    /**
     * Folds the time since this player's last flush into their playtime total
     * and stamps them as seen now.
     *
     * @param uuid The online player to flush.
     */
    public static void flush(@Nonnull UUID uuid){
        PlayerRecord record = BY_UUID.get(uuid);
        if(record == null){
            return;
        }

        long now = System.currentTimeMillis();
        Long previous = LAST_FLUSH.put(uuid, now);
        if(previous != null){
            record.addPlaytime(now - previous);
        }
        record.setLastSeen(now);
        dirty = true;
    }

    /**
     * Flushes a player one last time and stops tracking their session.
     *
     * @param uuid The departing player.
     */
    public static void onLeave(@Nonnull UUID uuid){
        flush(uuid);
        LAST_FLUSH.remove(uuid);
        persist(true);
    }

    /**
     * @param uuid The player to look up.
     * @return their record, or {@code null} if the server has never seen them.
     */
    @Nullable
    public static PlayerRecord get(@Nonnull UUID uuid){
        return BY_UUID.get(uuid);
    }

    /**
     * Looks a player up by name, case-insensitively.
     *
     * @param username The name to look up.
     * @return their record, or {@code null} if no player by that name has
     *         played here.
     */
    @Nullable
    public static PlayerRecord getByName(@Nonnull String username){
        UUID uuid = BY_NAME.get(username.toLowerCase(Locale.ROOT));
        return uuid == null ? null : BY_UUID.get(uuid);
    }

    /**
     * A player's total playtime including the part of the current session that
     * has not been flushed yet, so {@code /playtime} never reads as stale.
     *
     * @param uuid The player to total.
     * @return total playtime in milliseconds, or {@code 0} if unknown.
     */
    public static long getLivePlaytimeMillis(@Nonnull UUID uuid){
        PlayerRecord record = BY_UUID.get(uuid);
        if(record == null){
            return 0L;
        }

        long total = record.getPlaytimeMillis();
        Long since = LAST_FLUSH.get(uuid);
        if(since != null){
            total += Math.max(0L, System.currentTimeMillis() - since);
        }
        return total;
    }

    /**
     * Writes the index to disk if anything has changed.
     *
     * @param force {@code true} to save regardless of how recently the last
     *              save happened - used on disconnect, where the change is
     *              worth a write on its own.
     */
    public static synchronized void persist(boolean force){
        Config<PlayerIndexData> file = dataFile;
        if(file == null || !dirty){
            return;
        }

        long now = System.currentTimeMillis();
        if(!force && now - lastSaveMillis < SAVE_INTERVAL_MILLIS){
            return;
        }

        List<PlayerRecord> records = new ArrayList<>(BY_UUID.values());
        file.get().setPlayers(records.toArray(PlayerRecord[]::new));
        file.save();

        lastSaveMillis = now;
        dirty = false;
    }
}
