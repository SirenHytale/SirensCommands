package plugin.siren.Utils;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.accessor.SectionReader;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import org.joml.Vector3d;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Walking a line through the world's blocks, for the commands that need to
 * know what a player is looking at.
 *
 * <p>Goes through the chunk store's own references rather than any
 * {@code World}-level block accessor, which is not safe for a chunk that may
 * not be resident. Since engine 0.7.0 blocks live on chunk sections, read
 * through the engine's own {@link SectionReader} (it loads nothing and caches
 * each section it resolves). An unloaded column stops the walk rather than
 * being guessed at.</p>
 */
public final class Raycast {

    /** How far apart samples are taken, in blocks. */
    private static final double STEP = 0.5;

    private Raycast(){
    }

    /**
     * The result of a walk: where it ended, and why.
     *
     * @param position   The block the walk settled on.
     * @param hitBlock   {@code true} if it stopped at a solid block rather than
     *                   running out of range.
     */
    public record Hit(@Nonnull Vector3d position, boolean hitBlock) {
    }

    /**
     * Walks forward until the ray meets a solid block, and reports the last
     * empty spot before it - where a player could stand.
     *
     * @param world       The world to walk through.
     * @param origin      Where the ray starts, usually the player's eyes.
     * @param direction   A normalized look direction.
     * @param maxDistance How far to look.
     * @return the landing spot, or {@code null} if nothing was hit within
     *         range.
     */
    @Nullable
    public static Hit toSurface(@Nonnull World world, @Nonnull Vector3d origin,
                                @Nonnull Vector3d direction, double maxDistance){
        SectionReader blocks = new SectionReader(world.getChunkStore());
        boolean columnLoaded = false;
        int columnX = Integer.MIN_VALUE;
        int columnZ = Integer.MIN_VALUE;

        Vector3d lastEmpty = null;

        for(double along = STEP; along <= maxDistance; along += STEP){
            int x = (int) Math.floor(origin.x() + direction.x() * along);
            int y = (int) Math.floor(origin.y() + direction.y() * along);
            int z = (int) Math.floor(origin.z() + direction.z() * along);

            // One chunk lookup per COLUMN rather than per step - the lookup is
            // the expensive half, and a long ray crosses only a few chunks.
            if(x >> 5 != columnX || z >> 5 != columnZ){
                columnX = x >> 5;
                columnZ = z >> 5;
                columnLoaded = isColumnLoaded(world, x, z);
            }

            if(!columnLoaded){
                return null;
            }

            if(blocks.getBlock(x, y, z) != BlockType.EMPTY_ID){
                return lastEmpty == null ? null : new Hit(lastEmpty, true);
            }

            lastEmpty = new Vector3d(x + 0.5, y, z + 0.5);
        }

        return null;
    }

    /**
     * Walks through whatever is in front of the player and reports the first
     * standable spot on the other side - the {@code /thru} move.
     *
     * <p>Requires two blocks of clear space so the player does not land inside
     * a ceiling, and keeps going past a wall that turns out to be thicker than
     * one block.</p>
     *
     * @param world       The world to walk through.
     * @param origin      Where the ray starts.
     * @param direction   A normalized look direction.
     * @param maxDistance How far to look.
     * @return the landing spot, or {@code null} if there is no opening within
     *         range.
     */
    @Nullable
    public static Hit throughWall(@Nonnull World world, @Nonnull Vector3d origin,
                                  @Nonnull Vector3d direction, double maxDistance){
        SectionReader blocks = new SectionReader(world.getChunkStore());
        boolean columnLoaded = false;
        int columnX = Integer.MIN_VALUE;
        int columnZ = Integer.MIN_VALUE;

        boolean insideWall = false;

        for(double along = STEP; along <= maxDistance; along += STEP){
            int x = (int) Math.floor(origin.x() + direction.x() * along);
            int y = (int) Math.floor(origin.y() + direction.y() * along);
            int z = (int) Math.floor(origin.z() + direction.z() * along);

            if(x >> 5 != columnX || z >> 5 != columnZ){
                columnX = x >> 5;
                columnZ = z >> 5;
                columnLoaded = isColumnLoaded(world, x, z);
            }

            if(!columnLoaded){
                return null;
            }

            boolean solid = blocks.getBlock(x, y, z) != BlockType.EMPTY_ID;

            if(solid){
                insideWall = true;
                continue;
            }

            // Only interested in empty space that comes AFTER something solid -
            // otherwise /thru would just be a short /jump.
            if(!insideWall){
                continue;
            }

            // Two blocks of headroom, or the player is teleported into a
            // ceiling and immediately suffocates.
            if(blocks.getBlock(x, y + 1, z) == BlockType.EMPTY_ID){
                return new Hit(new Vector3d(x + 0.5, y, z + 0.5), true);
            }
        }

        return null;
    }

    /** @return whether the chunk column covering that position is currently resident. */
    private static boolean isColumnLoaded(@Nonnull World world, int blockX, int blockZ){
        long chunkIndex = ChunkUtil.indexChunkFromBlock(blockX, blockZ);
        Ref<ChunkStore> chunkRef = world.getChunkStore().getChunkReference(chunkIndex);
        return chunkRef != null && chunkRef.isValid();
    }
}
