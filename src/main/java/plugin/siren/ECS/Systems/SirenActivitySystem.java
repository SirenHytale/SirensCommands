package plugin.siren.ECS.Systems;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.DelayedEntitySystem;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.SirensCommands;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.PlayerIndex;
import plugin.siren.Utils.TeleportUtil;
import plugin.siren.Utils.Text;
import plugin.siren.Utils.TpaManager;
import plugin.siren.Utils.WarmupManager;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.UUID;

/**
 * The one recurring job in the mod: samples each online player once a second to
 * decide whether they are still at the keyboard, folds their playtime into the
 * index, runs teleport warmups down, and reaps expired teleport requests.
 *
 * <p>All four are here rather than in four systems because they all need the
 * same thing - the player's live position on their own world thread - and
 * sampling it once is cheaper than four systems each walking the same
 * archetypes.</p>
 *
 * <p>One second rather than the coarser interval playtime alone would need: a
 * teleport warmup has to feel responsive, and everything else is a handful of
 * field reads per online player.</p>
 */
public class SirenActivitySystem extends DelayedEntitySystem<EntityStore> {

    /** How often this system runs, in seconds. */
    public static final float TICK_INTERVAL_SECONDS = 1.0f;

    private static final Query<EntityStore> QUERY = Query.and(
            Player.getComponentType(),
            PlayerRef.getComponentType(),
            TransformComponent.getComponentType(),
            HeadRotation.getComponentType());

    /**
     * When the server-wide housekeeping last ran.
     *
     * <p>The tick below is per PLAYER, not per tick, so without this the
     * request reaper would walk its map once for every online player every
     * second. Static rather than per-instance because the housekeeping is
     * server-wide while this system is instantiated per entity store - one
     * world running it is enough. An atomic compare-and-set rather than a
     * volatile check-then-write, so two world threads ticking simultaneously
     * cannot both win the same interval.</p>
     */
    private static final java.util.concurrent.atomic.AtomicLong lastHousekeepMillis =
            new java.util.concurrent.atomic.AtomicLong();

    /** How often the server-wide housekeeping runs, in milliseconds. */
    private static final long HOUSEKEEP_INTERVAL_MILLIS = 1000L;

    /**
     * Players whose AFK kick was queued, and when.
     *
     * <p>Kept after the queued kick runs, not cleared by it: the player is
     * still in the store until their removal finishes, and a second tick must
     * not queue a second disconnect meanwhile. Stale stamps are pruned (and
     * {@link #forget} suits a leave hook). A stamp, not a plain set, because the queued task can
     * also never run - the store can throw before it drains the command buffer
     * - and a set entry then exempted that player from the AFK kick for the rest
     * of their session. Past {@link #KICK_RETRY_MILLIS} a still-present player
     * is kicked again.</p>
     */
    private static final Map<UUID, Long> kickQueued = new java.util.concurrent.ConcurrentHashMap<>();

    /** How long a queued AFK kick is given to take effect before it is queued again. */
    private static final long KICK_RETRY_MILLIS = 30_000L;

    public SirenActivitySystem(float intervalSec){
        super(intervalSec);
    }

    @Nonnull
    @Override
    public Query<EntityStore> getQuery(){
        return QUERY;
    }

    @Override
    public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> archetypeChunk,
                     @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer){
        PlayerRef playerRef = archetypeChunk.getComponent(index, PlayerRef.getComponentType());
        TransformComponent transform = archetypeChunk.getComponent(index, TransformComponent.getComponentType());
        HeadRotation head = archetypeChunk.getComponent(index, HeadRotation.getComponentType());
        if(playerRef == null || transform == null || head == null){
            return;
        }

        UUID uuid = playerRef.getUuid();
        if(uuid == null){
            return;
        }

        var position = transform.getPosition();
        var rotation = head.getRotation();

        double x = position.x();
        double y = position.y();
        double z = position.z();

        boolean moved = AfkManager.sample(uuid, x, y, z, rotation.pitch(), rotation.yaw());

        PlayerIndex.flush(uuid);

        handleAfk(playerRef, uuid, moved, commandBuffer);
        handleWarmup(playerRef, uuid, x, y, z);

        housekeep();
    }

    /**
     * The server-wide work that has to run somewhere with a regular heartbeat,
     * rate-limited so it happens once a second rather than once per online
     * player per second.
     */
    private void housekeep(){
        long now = System.currentTimeMillis();
        long last = lastHousekeepMillis.get();
        if(now - last < HOUSEKEEP_INTERVAL_MILLIS || !lastHousekeepMillis.compareAndSet(last, now)){
            return;
        }

        reapExpiredRequests();
        // Self-throttling to its own save interval - this only offers it the
        // chance.
        PlayerIndex.persist(false);
    }

    /**
     * Marks a player away once they have been still long enough, brings them
     * back the moment they move, and kicks them if the owner asked for that.
     */
    private void handleAfk(@Nonnull PlayerRef playerRef, @Nonnull UUID uuid, boolean moved,
                           @Nonnull CommandBuffer<EntityStore> commandBuffer){
        var config = SirensCommands.getConfig();
        boolean afk = AfkManager.isAfk(uuid);

        if(moved){
            // Only an automatic away state clears on movement. Somebody who
            // typed /afk and then nudged a key has not come back - they clear
            // it themselves with a second /afk.
            //
            // Read before clearing rather than clear-then-restore: restoring a
            // manual state would stamp it with a fresh timestamp every tick the
            // player twitched, so /seen and /whois would report an away
            // duration that kept resetting to zero.
            AfkManager.AfkState state = AfkManager.getState(uuid);
            if(state != null && state.isAutomatic()){
                AfkManager.clearAfk(uuid);
                announce(Message.translation("server.commands.sirenscommands.afk.returned")
                        .param("username", playerRef.getUsername())
                        .color(Text.MUTED));
            }
            return;
        }

        long idleMillis = AfkManager.getIdleMillis(uuid);

        if(!afk && config.getAfkAutoMinutes() > 0
                && idleMillis >= config.getAfkAutoMinutes() * 60_000L){
            AfkManager.setAfk(uuid, null, true);
            announce(Message.translation("server.commands.sirenscommands.afk.nowAway")
                    .param("username", playerRef.getUsername())
                    .color(Text.MUTED));
            return;
        }

        if(config.getAfkKickMinutes() > 0
                && idleMillis >= config.getAfkKickMinutes() * 60_000L
                && !playerRef.hasPermission("sirenscommands.afk.exempt")){
            // Never disconnect inside the tick: removePlayer runs synchronously
            // and Store.removeEntity asserts the store is not processing. Queue
            // it on the command buffer, which the store drains after the tick's
            // processing lock is released. Guarded so a second tick cannot
            // queue a second kick for the same player - see kickQueued.
            if(!claimKick(uuid)){
                return;
            }
            commandBuffer.run(s -> {
                try {
                    if(playerRef.isValid()){
                        playerRef.getPacketHandler().disconnect(
                                Message.translation("server.commands.sirenscommands.afk.kicked"));
                    }
                } catch(Exception e){
                    // A world that is already stopping must not throw out of the drain.
                }
            });
        }
    }

    /**
     * True when no kick is pending for {@code uuid}, or the pending one is
     * older than {@link #KICK_RETRY_MILLIS} - and then records a fresh one. One
     * atomic step, so two ticks can never both queue. Old rows of players who
     * left without {@link #forget} are pruned once the map grows.
     */
    private static boolean claimKick(@Nonnull UUID uuid){
        long now = System.currentTimeMillis();
        boolean[] claimed = {false};
        kickQueued.compute(uuid, (key, queuedAt) -> {
            if(queuedAt != null && now - queuedAt < KICK_RETRY_MILLIS){
                return queuedAt;
            }
            claimed[0] = true;
            return now;
        });
        if(claimed[0] && kickQueued.size() > 64){
            kickQueued.entrySet().removeIf(e -> now - e.getValue() >= KICK_RETRY_MILLIS);
        }
        return claimed[0];
    }

    /** Forgets {@code uuid}'s pending AFK kick - for the leave path, once the player is gone. */
    public static void forget(@Nonnull UUID uuid){
        kickQueued.remove(uuid);
    }

    /**
     * Advances a pending teleport warmup: cancels it if the player walked off,
     * otherwise fires it once the clock runs out.
     */
    private void handleWarmup(@Nonnull PlayerRef playerRef, @Nonnull UUID uuid, double x, double y, double z){
        WarmupManager.Warmup warmup = WarmupManager.peek(uuid);
        if(warmup == null){
            return;
        }

        if(SirensCommands.getConfig().isTpaCancelOnMove() && warmup.hasMoved(x, y, z)){
            WarmupManager.cancel(uuid);
            playerRef.sendMessage(Text.error("server.commands.sirenscommands.tpa.warmupMoved"));
            return;
        }

        if(!warmup.isReady()){
            return;
        }

        // Remove before teleporting: the teleport hops threads, and leaving the
        // entry in place would let the next tick fire it a second time.
        WarmupManager.cancel(uuid);

        TeleportUtil.teleportToPlayer(uuid, warmup.getDestination(),
                TpaManager.HISTORY_REASON, success -> {
                    if(success){
                        playerRef.sendMessage(Message.translation("server.commands.sirenscommands.tpa.teleported")
                                .param("username", warmup.getDestinationName())
                                .color(Text.SUCCESS));
                    } else {
                        playerRef.sendMessage(Text.error("server.commands.sirenscommands.tpa.targetGone"));
                    }
                });
    }

    /**
     * Tells both parties when a request runs out, rather than letting it vanish
     * silently and leaving the requester waiting on an answer that will never
     * come.
     */
    private void reapExpiredRequests(){
        for(Map.Entry<UUID, TpaManager.Request> entry : TpaManager.reapExpired()){
            TpaManager.Request request = entry.getValue();

            PlayerRef target = Universe.get().getPlayer(entry.getKey());
            if(target != null){
                target.sendMessage(Message.translation("server.commands.sirenscommands.tpa.expiredTarget")
                        .param("username", request.getRequesterName())
                        .color(Text.MUTED));
            }

            PlayerRef requester = Universe.get().getPlayer(request.getRequester());
            if(requester != null){
                requester.sendMessage(Text.error("server.commands.sirenscommands.tpa.expiredRequester"));
            }
        }
    }

    /**
     * Sends a line to everyone online, if the owner left AFK announcements on.
     */
    private void announce(@Nonnull Message message){
        if(!SirensCommands.getConfig().isAfkBroadcast()){
            return;
        }
        for(PlayerRef playerRef : Universe.get().getPlayers()){
            playerRef.sendMessage(message);
        }
    }
}
