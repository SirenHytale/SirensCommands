package plugin.siren.Utils.Data;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * What the server remembers about one player whether or not they are online:
 * who they are, when they first joined, when they were last seen, and how long
 * they have played in total.
 *
 * <p>Owned and indexed by {@link plugin.siren.Utils.PlayerIndex} - mutate only
 * through it, so the in-memory index and the persisted file cannot drift.</p>
 */
public class PlayerRecord {

    public static final BuilderCodec<PlayerRecord> CODEC = BuilderCodec.builder(PlayerRecord.class, PlayerRecord::new)
            .append(new KeyedCodec<String>("Uuid", Codec.STRING),
                    (record, value) -> record.uuid = value,
                    (record) -> record.uuid)
            .add()
            .append(new KeyedCodec<String>("Username", Codec.STRING),
                    (record, value) -> record.username = value,
                    (record) -> record.username)
            .add()
            .append(new KeyedCodec<Long>("FirstJoin", Codec.LONG),
                    (record, value) -> record.firstJoin = value,
                    (record) -> record.firstJoin)
            .add()
            .append(new KeyedCodec<Long>("LastSeen", Codec.LONG),
                    (record, value) -> record.lastSeen = value,
                    (record) -> record.lastSeen)
            .add()
            .append(new KeyedCodec<Long>("PlaytimeMillis", Codec.LONG),
                    (record, value) -> record.playtimeMillis = value,
                    (record) -> record.playtimeMillis)
            .add()
            .build();

    @Nullable
    private String uuid;
    @Nullable
    private String username;
    private long firstJoin;
    private long lastSeen;
    private long playtimeMillis;

    public PlayerRecord(){
    }

    public PlayerRecord(@Nonnull String uuid, @Nonnull String username, long firstJoin){
        this.uuid = uuid;
        this.username = username;
        this.firstJoin = firstJoin;
        this.lastSeen = firstJoin;
        this.playtimeMillis = 0L;
    }

    @Nullable
    public String getUuid(){
        return uuid;
    }

    @Nullable
    public String getUsername(){
        return username;
    }

    /**
     * Keeps the recorded name current. A player who renames should still be
     * findable by the name they use now.
     *
     * @param username The name they connected with.
     */
    public void setUsername(@Nonnull String username){
        this.username = username;
    }

    public long getFirstJoin(){
        return firstJoin;
    }

    public long getLastSeen(){
        return lastSeen;
    }

    public void setLastSeen(long value){
        this.lastSeen = value;
    }

    public long getPlaytimeMillis(){
        return playtimeMillis;
    }

    public void setPlaytimeMillis(long value){
        this.playtimeMillis = value;
    }

    /**
     * Adds elapsed time to the running total.
     *
     * @param millis The elapsed time to add. Non-positive values are ignored,
     *               so a clock adjustment cannot walk the total backwards.
     */
    public void addPlaytime(long millis){
        if(millis > 0L){
            this.playtimeMillis += millis;
        }
    }
}
