package plugin.siren.Utils.Data;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * One piece of mail: who it is for, who sent it, when, and what it says.
 *
 * <p>Carries its own recipient rather than living under a per-recipient key,
 * so the whole mailbox file is one flat array - the same shape
 * {@link PlayerIndexData} uses, and the shape this codec system persists most
 * comfortably.</p>
 */
public class MailMessage {

    public static final BuilderCodec<MailMessage> CODEC = BuilderCodec.builder(MailMessage.class, MailMessage::new)
            .append(new KeyedCodec<String>("To", Codec.STRING),
                    (mail, value) -> mail.to = value,
                    (mail) -> mail.to)
            .add()
            .append(new KeyedCodec<String>("FromName", Codec.STRING),
                    (mail, value) -> mail.fromName = value,
                    (mail) -> mail.fromName)
            .add()
            .append(new KeyedCodec<Long>("Sent", Codec.LONG),
                    (mail, value) -> mail.sent = value,
                    (mail) -> mail.sent)
            .add()
            .append(new KeyedCodec<String>("Body", Codec.STRING),
                    (mail, value) -> mail.body = value,
                    (mail) -> mail.body)
            .add()
            .append(new KeyedCodec<Boolean>("Read", Codec.BOOLEAN),
                    (mail, value) -> mail.read = value,
                    (mail) -> mail.read)
            .add()
            // Additive: letters written before this key existed decode with a
            // null sender UUID and simply cannot be matched against an ignore
            // list - they are shown as before rather than dropped.
            .append(new KeyedCodec<String>("FromUuid", Codec.STRING),
                    (mail, value) -> mail.fromUuid = value,
                    (mail) -> mail.fromUuid)
            .add()
            .build();

    @Nullable
    private String to;
    @Nullable
    private String fromName;
    @Nullable
    private String fromUuid;
    private long sent;
    @Nullable
    private String body;
    private boolean read;

    public MailMessage(){
    }

    public MailMessage(@Nonnull String to, @Nonnull String fromName, @Nonnull String fromUuid,
                       long sent, @Nonnull String body){
        this.to = to;
        this.fromName = fromName;
        this.fromUuid = fromUuid;
        this.sent = sent;
        this.body = body;
        this.read = false;
    }

    /**
     * @return the recipient's UUID as a string.
     */
    @Nullable
    public String getTo(){
        return to;
    }

    /**
     * The sender's name as it was when they sent it.
     *
     * <p>Captured rather than resolved on read: a letter should still say who
     * wrote it after they have renamed, or left the server entirely.</p>
     *
     * @return the sender's name.
     */
    @Nullable
    public String getFromName(){
        return fromName;
    }

    /**
     * @return the sender's UUID as a string, or {@code null} on letters
     *         written before the mod recorded it.
     */
    @Nullable
    public String getFromUuid(){
        return fromUuid;
    }

    public long getSent(){
        return sent;
    }

    @Nullable
    public String getBody(){
        return body;
    }

    public boolean isRead(){
        return read;
    }

    public void setRead(boolean value){
        this.read = value;
    }
}
