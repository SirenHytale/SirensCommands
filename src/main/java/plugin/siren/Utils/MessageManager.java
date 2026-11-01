package plugin.siren.Utils;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The live state private messaging needs: who each player would reply to, who
 * is refusing messages, and which staff are watching.
 *
 * <p>Reply targets are in memory only, and correctly so - a reply target is a
 * fact about the conversation you are in, not about your account. After a
 * restart there is no conversation left to reply to.</p>
 *
 * <p>The other two mirror persisted fields on
 * {@link plugin.siren.ECS.Components.SirenPlayerComponent}. They are cached
 * here because delivering one message would otherwise mean reading a component
 * off every other world's thread to find the spies - the mirror is loaded when
 * a player joins and written through whenever they toggle, so the cache cannot
 * drift from the file.</p>
 */
public final class MessageManager {

    private static final Map<UUID, UUID> REPLY_TARGETS = new ConcurrentHashMap<>();
    /** Players who have turned private messages off. */
    private static final Set<UUID> REFUSING = ConcurrentHashMap.newKeySet();
    /** Staff watching other people's messages. */
    private static final Set<UUID> SPIES = ConcurrentHashMap.newKeySet();
    /** listener -> who they have chosen not to hear from. */
    private static final Map<UUID, Set<UUID>> IGNORING = new ConcurrentHashMap<>();

    private MessageManager(){
    }

    /**
     * Loads a joining player's persisted messaging preferences into the live
     * cache.
     *
     * @param player           The joining player.
     * @param acceptsMessages  Whether they accept private messages.
     * @param socialSpy        Whether they are watching other people's.
     * @param ignored          Who they have chosen not to hear from.
     */
    public static void load(@Nonnull UUID player, boolean acceptsMessages, boolean socialSpy,
                            @Nonnull Set<UUID> ignored){
        if(acceptsMessages){
            REFUSING.remove(player);
        } else {
            REFUSING.add(player);
        }

        if(socialSpy){
            SPIES.add(player);
        } else {
            SPIES.remove(player);
        }

        setIgnored(player, ignored);
    }

    /**
     * Whether one player has chosen not to hear from another.
     *
     * <p>Read from this cache rather than from a component because the only
     * caller that matters is the chat event, which is an async event
     * with no guarantee of running on anybody's world thread - touching an
     * entity component from there would be unsafe.</p>
     *
     * @param listener The player who might be ignoring.
     * @param speaker  The player who might be ignored.
     * @return {@code true} if {@code listener} is ignoring {@code speaker}.
     */
    public static boolean isIgnoring(@Nonnull UUID listener, @Nonnull UUID speaker){
        Set<UUID> ignored = IGNORING.get(listener);
        return ignored != null && ignored.contains(speaker);
    }

    /**
     * Updates the live ignore cache. The caller is responsible for writing the
     * same list to the player's component.
     *
     * @param player  The player whose list this is.
     * @param ignored Their new list.
     */
    public static void setIgnored(@Nonnull UUID player, @Nonnull Set<UUID> ignored){
        if(ignored.isEmpty()){
            IGNORING.remove(player);
            return;
        }

        Set<UUID> live = ConcurrentHashMap.newKeySet();
        live.addAll(ignored);
        IGNORING.put(player, live);
    }

    /**
     * @param player The player being messaged.
     * @return {@code true} if they are willing to receive private messages.
     */
    public static boolean acceptsMessages(@Nonnull UUID player){
        return !REFUSING.contains(player);
    }

    /**
     * Updates the live cache after a player toggles their messages. The caller
     * is responsible for writing the same value to their component.
     *
     * @param player  The player.
     * @param accepts Their new setting.
     */
    public static void setAcceptsMessages(@Nonnull UUID player, boolean accepts){
        if(accepts){
            REFUSING.remove(player);
        } else {
            REFUSING.add(player);
        }
    }

    /**
     * @return every player currently watching other people's messages.
     */
    @Nonnull
    public static Set<UUID> getSpies(){
        return SPIES;
    }

    /**
     * Updates the live cache after a staff member toggles social spy. The
     * caller is responsible for writing the same value to their component.
     *
     * @param player  The staff member.
     * @param spying  Their new setting.
     */
    public static void setSocialSpy(@Nonnull UUID player, boolean spying){
        if(spying){
            SPIES.add(player);
        } else {
            SPIES.remove(player);
        }
    }

    /**
     * Records a delivered message, so each party's {@code /r} points at the
     * other.
     *
     * <p>Both directions are set: the recipient replies to the sender, and the
     * sender's own reply target moves to whoever they just messaged. Without
     * the second half, messaging someone new and then typing {@code /r} would
     * answer the wrong conversation.</p>
     *
     * @param sender    The player who sent the message.
     * @param recipient The player who received it.
     */
    public static void recordExchange(@Nonnull UUID sender, @Nonnull UUID recipient){
        REPLY_TARGETS.put(recipient, sender);
        REPLY_TARGETS.put(sender, recipient);
    }

    /**
     * @param player The player typing {@code /r}.
     * @return who they would be replying to, or {@code null} if nobody has
     *         messaged them this session.
     */
    @Nullable
    public static UUID getReplyTarget(@Nonnull UUID player){
        return REPLY_TARGETS.get(player);
    }

    /**
     * Forgets a departing player's conversation state.
     *
     * <p>Only their own entry is removed, not the entries pointing AT them:
     * a player who replies to someone who just logged off should be told that
     * plainly, which needs the target to still be known.</p>
     *
     * @param player The departing player.
     */
    public static void clear(@Nonnull UUID player){
        REPLY_TARGETS.remove(player);
        REFUSING.remove(player);
        SPIES.remove(player);
        IGNORING.remove(player);
    }
}
