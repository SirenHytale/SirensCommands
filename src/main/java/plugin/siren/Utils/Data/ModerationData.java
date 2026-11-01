package plugin.siren.Utils.Data;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;

/**
 * Chat moderation state that has to outlive a restart, written to
 * {@code Data/Moderation.json}.
 *
 * <p>Mutes are persisted because a mute a player can clear by relogging is not
 * a moderation tool. The chat lock and the slow-mode delay are persisted for
 * the same reason: a raid that prompted them does not end because the server
 * restarted.</p>
 */
public class ModerationData {

    public static final BuilderCodec<ModerationData> CODEC = BuilderCodec.builder(ModerationData.class, ModerationData::new)
            .append(new KeyedCodec<String[]>("Muted", Codec.STRING_ARRAY),
                    (data, value) -> data.Muted = value == null ? new String[0] : value,
                    (data) -> data.Muted)
            .add()
            .append(new KeyedCodec<Boolean>("Chat-Locked", Codec.BOOLEAN),
                    (data, value) -> data.ChatLocked = value,
                    (data) -> data.ChatLocked)
            .add()
            .append(new KeyedCodec<Integer>("Slow-Chat-Seconds", Codec.INTEGER),
                    (data, value) -> data.SlowChatSeconds = value,
                    (data) -> data.SlowChatSeconds)
            .add()
            .append(new KeyedCodec<Boolean>("Lockdown", Codec.BOOLEAN),
                    (data, value) -> data.Lockdown = value,
                    (data) -> data.Lockdown)
            .add()
            .build();

    private String[] Muted = new String[0];
    private boolean ChatLocked = false;
    private int SlowChatSeconds = 0;
    private boolean Lockdown = false;

    public ModerationData(){
    }

    public String[] getMuted(){
        return Muted == null ? new String[0] : Muted;
    }

    public void setMuted(String[] muted){
        this.Muted = muted;
    }

    public boolean isChatLocked(){
        return ChatLocked;
    }

    public void setChatLocked(boolean value){
        this.ChatLocked = value;
    }

    public int getSlowChatSeconds(){
        return SlowChatSeconds;
    }

    public void setSlowChatSeconds(int value){
        this.SlowChatSeconds = value;
    }

    public boolean isLockdown(){
        return Lockdown;
    }

    public void setLockdown(boolean value){
        this.Lockdown = value;
    }
}
