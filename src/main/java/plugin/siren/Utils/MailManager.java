package plugin.siren.Utils;

import com.hypixel.hytale.server.core.util.Config;
import plugin.siren.Utils.Data.MailMessage;
import plugin.siren.Utils.Data.MailboxData;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The server's mailboxes: letters written to players who may not be online.
 *
 * <p>The live authoritative copy is in memory here; {@link MailboxData} is its
 * backing file. Every mutation persists immediately - mail is rare, and losing
 * a letter to a crash would be worse than the write.</p>
 */
public final class MailManager {

    /**
     * The most letters one player may be holding. Past this, senders are
     * refused rather than the oldest being dropped: silently eating mail is
     * worse than telling the sender it did not go.
     */
    public static final int MAX_MAILBOX_SIZE = 30;

    /** recipient uuid -> their letters, oldest first. */
    private static final Map<UUID, List<MailMessage>> BY_RECIPIENT = new ConcurrentHashMap<>();

    @Nullable
    private static Config<MailboxData> dataFile;

    private MailManager(){
    }

    /**
     * Loads the persisted mailboxes into memory. Called once, during setup.
     *
     * @param file The backing config file.
     */
    public static void init(@Nonnull Config<MailboxData> file){
        dataFile = file;
        BY_RECIPIENT.clear();

        for(MailMessage mail : file.get().getMail()){
            if(mail == null || mail.getTo() == null){
                continue;
            }
            try {
                UUID to = UUID.fromString(mail.getTo());
                BY_RECIPIENT.computeIfAbsent(to, k -> new CopyOnWriteArrayList<>()).add(mail);
            } catch(IllegalArgumentException e){
                // A corrupt row costs one letter, not the whole mailbox file.
            }
        }

        // Oldest first, so /mail read reads like a conversation rather than
        // whatever order the file happened to hold.
        for(List<MailMessage> box : BY_RECIPIENT.values()){
            box.sort(Comparator.comparingLong(MailMessage::getSent));
        }
    }

    /**
     * Files a letter.
     *
     * <p>Synchronized: two senders mailing the same recipient from different
     * world threads must not both pass the size check.</p>
     *
     * @param to       The recipient's UUID.
     * @param fromName The sender's name, captured now.
     * @param fromUuid The sender's UUID, captured so the recipient's ignore
     *                 list can be applied even when the letter arrives while
     *                 they are offline.
     * @param body     What they wrote.
     * @return {@code true} if it was accepted, {@code false} if the recipient's
     *         mailbox is full.
     */
    public static synchronized boolean send(@Nonnull UUID to, @Nonnull String fromName,
                                            @Nonnull UUID fromUuid, @Nonnull String body){
        List<MailMessage> box = BY_RECIPIENT.computeIfAbsent(to, k -> new CopyOnWriteArrayList<>());
        if(box.size() >= MAX_MAILBOX_SIZE){
            return false;
        }

        box.add(new MailMessage(to.toString(), fromName, fromUuid.toString(),
                System.currentTimeMillis(), body));
        persist();
        return true;
    }

    /**
     * Drops any letters this player received from senders they are ignoring.
     * Called when they join, once their persisted ignore list is in hand.
     *
     * <p>This is what closes the offline loophole: the send-time ignore check
     * reads the live cache, which only knows about ONLINE recipients - a
     * letter mailed to somebody offline lands unchecked. Their ignore list is
     * applied here instead, before they are told they have mail.</p>
     *
     * <p>Letters written before the sender's UUID was recorded cannot be
     * matched and are kept.</p>
     *
     * @param recipient The joining player.
     * @param ignoring  The UUIDs they are ignoring.
     */
    public static void purgeIgnored(@Nonnull UUID recipient, @Nonnull java.util.Set<UUID> ignoring){
        if(ignoring.isEmpty()){
            return;
        }

        List<MailMessage> box = BY_RECIPIENT.get(recipient);
        if(box == null || box.isEmpty()){
            return;
        }

        boolean changed = box.removeIf(mail -> {
            String from = mail.getFromUuid();
            if(from == null){
                return false;
            }
            try {
                return ignoring.contains(UUID.fromString(from));
            } catch(IllegalArgumentException e){
                return false;
            }
        });

        if(changed){
            persist();
        }
    }

    /**
     * @param recipient The player.
     * @return their letters, oldest first, or an empty list.
     */
    @Nonnull
    public static List<MailMessage> get(@Nonnull UUID recipient){
        List<MailMessage> box = BY_RECIPIENT.get(recipient);
        return box == null ? List.of() : new ArrayList<>(box);
    }

    /**
     * @param recipient The player.
     * @return how many letters they have not read yet.
     */
    public static int countUnread(@Nonnull UUID recipient){
        List<MailMessage> box = BY_RECIPIENT.get(recipient);
        if(box == null){
            return 0;
        }

        int unread = 0;
        for(MailMessage mail : box){
            if(!mail.isRead()){
                unread++;
            }
        }
        return unread;
    }

    /**
     * Marks every letter in a mailbox as read.
     *
     * <p>Read letters are kept rather than deleted, so a player can look at
     * them again - {@code /mail clear} is what throws them away.</p>
     *
     * @param recipient The player.
     */
    public static void markAllRead(@Nonnull UUID recipient){
        List<MailMessage> box = BY_RECIPIENT.get(recipient);
        if(box == null || box.isEmpty()){
            return;
        }

        boolean changed = false;
        for(MailMessage mail : box){
            if(!mail.isRead()){
                mail.setRead(true);
                changed = true;
            }
        }

        if(changed){
            persist();
        }
    }

    /**
     * Empties a mailbox.
     *
     * @param recipient The player.
     * @return how many letters were thrown away.
     */
    public static int clear(@Nonnull UUID recipient){
        List<MailMessage> box = BY_RECIPIENT.remove(recipient);
        if(box == null || box.isEmpty()){
            return 0;
        }

        persist();
        return box.size();
    }

    /**
     * Writes every mailbox back to disk.
     *
     * <p>Called on each mutation. Mail changes at human speed, so there is no
     * throttle to justify - and a letter lost to a crash is not recoverable
     * the way a minute of playtime is.</p>
     */
    private static synchronized void persist(){
        Config<MailboxData> file = dataFile;
        if(file == null){
            return;
        }

        List<MailMessage> all = new ArrayList<>();
        for(List<MailMessage> box : BY_RECIPIENT.values()){
            all.addAll(box);
        }

        file.get().setMail(all.toArray(MailMessage[]::new));
        file.save();
    }
}
