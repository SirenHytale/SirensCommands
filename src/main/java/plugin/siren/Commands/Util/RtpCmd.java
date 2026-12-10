package plugin.siren.Commands.Util;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.accessor.SectionReader;
import com.hypixel.hytale.server.core.universe.world.chunk.heightmap.HeightmapColumn;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import plugin.siren.SirensCommands;
import plugin.siren.Utils.Cooldowns;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.TeleportUtil;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Drops you somewhere random and survivable in your current world.
 *
 * <p>Finding "survivable" is the whole job. A candidate column has to be
 * loaded before its height can be read, and (engine 0.8) the sections at its
 * surface before its fluids can be, so each attempt loads both
 * asynchronously and then continues back on the world thread; a column that is
 * empty (no terrain generated) or whose surface block is under fluid is
 * rejected and the next candidate is tried, up to a configured attempt
 * limit.</p>
 *
 * <p>The full cooldown is only charged once a destination is actually found;
 * a search that comes up empty charges a short one instead - not free,
 * because even a failed attempt forces distant chunks to load.</p>
 */
public class RtpCmd extends AbstractPlayerCommand {

    /** The cooldown namespace, so this cannot collide with a kit's. */
    private static final String COOLDOWN_KEY = "rtp";

    /**
     * Charged when the search comes up empty. Much shorter than the real
     * cooldown - the player got nothing - but not free: every attempt forces
     * a far-away chunk to load, so a failing {@code /rtp} held down would
     * otherwise be an unbounded chunk-generation button.
     */
    private static final int FAILURE_COOLDOWN_SECONDS = 10;

    public RtpCmd(){
        super("rtp", "server.commands.sirenscommands.rtp.desc");

        addAliases("wild", "randomtp");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.rtp"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADVENTURER);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        var config = SirensCommands.getConfig();

        if(!config.isRtpEnabled()){
            context.sendMessage(Text.error("server.commands.sirenscommands.rtp.disabled"));
            return;
        }

        UUID uuid = playerRef.getUuid();
        if(uuid == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.rtp.failed"));
            return;
        }

        AfkManager.markActive(uuid);

        long waiting = Cooldowns.remaining(COOLDOWN_KEY, uuid);
        if(waiting > 0 && !playerRef.hasPermission("sirenscommands.rtp.nocooldown")){
            context.sendMessage(Message.translation("server.commands.sirenscommands.rtp.cooldown")
                    .param("duration", Text.duration(waiting))
                    .color(Text.ERROR));
            return;
        }

        context.sendMessage(Text.line("server.commands.sirenscommands.rtp.searching"));
        attempt(context, ref, playerRef, world, uuid, config.getRtpMaxAttempts());
    }

    /**
     * Tries one random column, and recurses onto the next if it is no good.
     *
     * <p>Recursion rather than a loop because each attempt has to wait on a
     * chunk load; the depth is bounded by the configured attempt limit.</p>
     *
     * @param remaining How many attempts are left, including this one.
     */
    private static void attempt(@Nonnull CommandContext context, @Nonnull Ref<EntityStore> ref,
                                @Nonnull PlayerRef playerRef, @Nonnull World world,
                                @Nonnull UUID uuid, int remaining){
        if(remaining <= 0){
            Cooldowns.set(COOLDOWN_KEY, uuid,
                    Math.min(FAILURE_COOLDOWN_SECONDS, SirensCommands.getConfig().getRtpCooldownSeconds()));
            context.sendMessage(Text.error("server.commands.sirenscommands.rtp.noSpot"));
            return;
        }

        var config = SirensCommands.getConfig();
        var random = ThreadLocalRandom.current();

        // A random angle and a random distance inside the configured ring,
        // rather than a random point in a square - a square would cluster
        // destinations in its corners and could land inside the minimum radius.
        double angle = random.nextDouble() * Math.PI * 2.0;
        double distance = config.getRtpMinRadius()
                + random.nextDouble() * (config.getRtpMaxRadius() - config.getRtpMinRadius());

        int x = (int) Math.round(Math.cos(angle) * distance);
        int z = (int) Math.round(Math.sin(angle) * distance);

        // Loads (or generates) the column; the stage runs on the world's own
        // thread, which is where its chunk store may be read.
        world.getChunkStore().getChunkReferenceAsync(ChunkUtil.indexChunkFromBlock(x, z)).thenAcceptAsync(columnRef -> {
            if(!ref.isValid()){
                return;
            }

            int top = surfaceHeight(world, columnRef, x, z);
            if(top == NOT_LANDABLE){
                attempt(context, ref, playerRef, world, uuid, remaining - 1);
                return;
            }

            // Engine 0.8: the column load above brought the heightmap but no
            // block sections. The fluid check reads the surface block and the
            // one above it, so load their sections first - an unloaded section
            // reads as "no fluid", which would land the player in a lake or in
            // lava. The continuation runs back on the world thread.
            loadSurfaceSections(world, x, top, z).thenAcceptAsync(ignored -> {
                if(!ref.isValid()){
                    return;
                }

                int height = isDryLanding(world, x, top, z) ? top : NOT_LANDABLE;
                if(height == NOT_LANDABLE){
                    attempt(context, ref, playerRef, world, uuid, remaining - 1);
                    return;
                }

                // Half a block in on both axes so the player lands in the middle of
                // the column rather than on its corner seam.
                TeleportUtil.teleportToPosition(ref, world, null,
                        new Vector3d(x + 0.5, height + 1.0, z + 0.5),
                        Rotation3f.NaN,
                        "Siren rtp");

                Cooldowns.set(COOLDOWN_KEY, uuid, config.getRtpCooldownSeconds());

                context.sendMessage(Message.translation("server.commands.sirenscommands.rtp.arrived")
                        .param("position", Text.position(x, height + 1.0, z))
                        .color(Text.SUCCESS));
            }, world);
        }, world);
    }

    /** What {@link #landingHeight} answers for a column nobody can be dropped on. */
    private static final int NOT_LANDABLE = Integer.MIN_VALUE;

    /**
     * The column's surface height, if it has terrain at all.
     *
     * <p>Engine 0.7.0+ keeps the height on the column's {@link HeightmapColumn}
     * (filled when the column loads or generates, so no section is needed).</p>
     *
     * @param columnRef The loaded column containing the position, or null if the load produced none.
     * @return the Y of the column's top block, or {@link #NOT_LANDABLE} for an
     *         empty column (the void).
     */
    private static int surfaceHeight(@Nonnull World world, Ref<ChunkStore> columnRef, int x, int z){
        if(columnRef == null || !columnRef.isValid()){
            return NOT_LANDABLE;
        }

        HeightmapColumn heightmap = world.getChunkStore().getStore()
                .getComponent(columnRef, HeightmapColumn.getComponentType());
        if(heightmap == null){
            return NOT_LANDABLE;
        }

        // An empty column reads as HeightmapColumn.NO_HEIGHT, which is what the
        // void reads as. No fixed world-height bound: since engine 0.7.0 a world
        // can hold sections above and below the legacy 0-319 range.
        int height = heightmap.getHeight(x, z);
        return height == HeightmapColumn.NO_HEIGHT ? NOT_LANDABLE : height;
    }

    /**
     * Loads (or generates) the section holding the surface block and the one
     * holding the block above it - one section unless the surface sits on a
     * section's top layer. A failed load completes normally; the residency
     * check in {@link #isDryLanding} then refuses the spot.
     */
    @Nonnull
    private static CompletableFuture<Void> loadSurfaceSections(@Nonnull World world, int x, int top, int z){
        ChunkStore chunkStore = world.getChunkStore();
        int chunkX = ChunkUtil.chunkCoordinate(x);
        int chunkZ = ChunkUtil.chunkCoordinate(z);
        int low = ChunkUtil.chunkCoordinate(top);
        int high = ChunkUtil.chunkCoordinate(top + 1);

        CompletableFuture<Ref<ChunkStore>> first = chunkStore.getChunkSectionReferenceAsync(chunkX, low, chunkZ)
                .exceptionally(failed -> null);
        if(high == low){
            return first.thenApply(ignored -> null);
        }
        CompletableFuture<Ref<ChunkStore>> second = chunkStore.getChunkSectionReferenceAsync(chunkX, high, chunkZ)
                .exceptionally(failed -> null);
        return CompletableFuture.allOf(first, second);
    }

    /**
     * Whether the surface block at {@code top} and the block above it are free
     * of fluid, read through the engine's own {@link SectionReader}. A non-zero
     * fluid level means water or lava; neither is a landing. A section that is
     * still not in memory (and is one the world can hold) refuses the spot
     * rather than reading as dry. World thread only.
     */
    private static boolean isDryLanding(@Nonnull World world, int x, int top, int z){
        ChunkStore chunkStore = world.getChunkStore();
        SectionReader blocks = new SectionReader(chunkStore);
        for(int y = top; y <= top + 1; y++){
            boolean resident = blocks.hasStorageInMemory(x, y, z)
                    || !chunkStore.canContainSection(ChunkUtil.chunkCoordinate(x),
                            ChunkUtil.chunkCoordinate(y), ChunkUtil.chunkCoordinate(z));
            if(!resident || blocks.getFluidLevel(x, y, z) != 0){
                return false;
            }
        }
        return true;
    }
}
