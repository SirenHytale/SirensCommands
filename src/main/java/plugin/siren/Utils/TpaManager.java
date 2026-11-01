package plugin.siren.Utils;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The outstanding teleport requests, keyed by the player who has to answer
 * them.
 *
 * <p>One pending request per target at a time. Queueing them would mean
 * {@code /tpaccept} silently picks somebody, and a target spammed by three
 * players would have no way to tell which one they just let in; the newest
 * request replaces the previous one and the superseded requester is told so.</p>
 *
 * <p>In memory only, and correctly so - a request that outlived a restart
 * would teleport somebody who has long since walked away.</p>
 */
public final class TpaManager {

    /**
     * The label a tpa teleport writes into {@code /tp history}. Shared by the
     * instant path and the warmup path, so the two cannot drift apart.
     */
    public static final String HISTORY_REASON = "Siren tpa";

    /**
     * Which way a request travels. {@code TO_TARGET} is {@code /tpa} - the
     * requester goes to the target. {@code TO_REQUESTER} is {@code /tpahere} -
     * the target comes to the requester.
     */
    public enum Direction {
        TO_TARGET,
        TO_REQUESTER
    }

    /**
     * One pending request.
     */
    public static final class Request {
        @Nonnull
        private final UUID requester;
        @Nonnull
        private final String requesterName;
        @Nonnull
        private final Direction direction;
        private final long expiresAtMillis;

        Request(@Nonnull UUID requester, @Nonnull String requesterName,
                @Nonnull Direction direction, long expiresAtMillis){
            this.requester = requester;
            this.requesterName = requesterName;
            this.direction = direction;
            this.expiresAtMillis = expiresAtMillis;
        }

        @Nonnull
        public UUID getRequester(){
            return requester;
        }

        @Nonnull
        public String getRequesterName(){
            return requesterName;
        }

        @Nonnull
        public Direction getDirection(){
            return direction;
        }

        public boolean isExpired(){
            return System.currentTimeMillis() >= expiresAtMillis;
        }
    }

    /** target -> the request awaiting their answer. */
    private static final Map<UUID, Request> PENDING = new ConcurrentHashMap<>();

    private TpaManager(){
    }

    /**
     * Files a request against a target, replacing any request already waiting
     * on them.
     *
     * @param target         The player who must answer.
     * @param requester      The player asking.
     * @param requesterName  The requester's name, captured now so the target
     *                       can be told who asked even if they log off.
     * @param direction      Which way the teleport would go.
     * @param expirySeconds  How long the target has to answer.
     * @return the request this one displaced, or {@code null} if the target had
     *         nothing pending.
     */
    @Nullable
    public static Request submit(@Nonnull UUID target, @Nonnull UUID requester,
                                 @Nonnull String requesterName, @Nonnull Direction direction,
                                 int expirySeconds){
        Request request = new Request(requester, requesterName, direction,
                System.currentTimeMillis() + (expirySeconds * 1000L));
        Request displaced = PENDING.put(target, request);
        return displaced != null && !displaced.isExpired() ? displaced : null;
    }

    /**
     * @param target The player who would be answering.
     * @return their pending request, or {@code null} if there is none or it has
     *         expired.
     */
    @Nullable
    public static Request peek(@Nonnull UUID target){
        Request request = PENDING.get(target);
        if(request == null){
            return null;
        }
        if(request.isExpired()){
            PENDING.remove(target, request);
            return null;
        }
        return request;
    }

    /**
     * Takes a target's pending request, removing it.
     *
     * @param target The player answering.
     * @return the request, or {@code null} if there was none to answer.
     */
    @Nullable
    public static Request consume(@Nonnull UUID target){
        Request request = peek(target);
        if(request != null){
            PENDING.remove(target, request);
        }
        return request;
    }

    /**
     * Withdraws whatever request this player has outstanding, for
     * {@code /tpcancel}.
     *
     * @param requester The player withdrawing.
     * @return the UUID of the player who no longer has to answer, or
     *         {@code null} if this player had nothing outstanding.
     */
    @Nullable
    public static UUID cancelFrom(@Nonnull UUID requester){
        for(Map.Entry<UUID, Request> entry : PENDING.entrySet()){
            Request request = entry.getValue();
            if(request.getRequester().equals(requester) && !request.isExpired()){
                PENDING.remove(entry.getKey(), request);
                return entry.getKey();
            }
        }
        return null;
    }

    /**
     * Drops every request involving this player, in either role. Called when
     * they disconnect - neither side of a request should survive one of the
     * parties leaving.
     *
     * @param player The departing player.
     */
    public static void clear(@Nonnull UUID player){
        PENDING.remove(player);
        PENDING.entrySet().removeIf(entry -> entry.getValue().getRequester().equals(player));
    }

    /**
     * Removes expired requests.
     *
     * <p>{@link #peek} already hides them, so this is only housekeeping to stop
     * the map growing on a server where requests are routinely ignored.</p>
     *
     * @return the targets whose requests just expired, so they and the
     *         requester can be told.
     */
    @Nonnull
    public static List<Map.Entry<UUID, Request>> reapExpired(){
        List<Map.Entry<UUID, Request>> expired = new ArrayList<>();
        for(Map.Entry<UUID, Request> entry : PENDING.entrySet()){
            if(entry.getValue().isExpired()){
                if(PENDING.remove(entry.getKey(), entry.getValue())){
                    expired.add(entry);
                }
            }
        }
        return expired;
    }
}
