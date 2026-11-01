package plugin.siren.Utils.Data;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;

/**
 * Every undelivered and unread letter on the server, written to
 * {@code Data/Mailboxes.json}.
 *
 * <p>Server-side rather than on {@code SirenPlayerComponent}, unlike homes.
 * That is not a stylistic choice: mail exists precisely so you can write to
 * somebody who is OFFLINE, and an offline player has no entity in any store to
 * hold a component. The recipient's own component could only ever be written
 * while they were already online, which is the one case mail is not needed
 * for.</p>
 *
 * <p>This file is DATA, not settings. {@link plugin.siren.Utils.MailManager}
 * holds the live authoritative copy and rewrites this from it.</p>
 */
public class MailboxData {

    public static final BuilderCodec<MailboxData> CODEC = BuilderCodec.builder(MailboxData.class, MailboxData::new)
            .append(new KeyedCodec<MailMessage[]>("Mail", ArrayCodec.ofBuilderCodec(MailMessage.CODEC, MailMessage[]::new)),
                    (data, value) -> data.Mail = value == null ? new MailMessage[0] : value,
                    (data) -> data.Mail)
            .add()
            .build();

    private MailMessage[] Mail = new MailMessage[0];

    public MailboxData(){
    }

    public MailMessage[] getMail(){
        return Mail;
    }

    public void setMail(MailMessage[] mail){
        this.Mail = mail;
    }
}
