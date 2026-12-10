package plugin.siren.Utils;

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
 * each section it resolves).</p>
 *
 * <p>Engine 0.8 loads sections on their own: a resident column no longer
 * means its blocks are readable, and {@link SectionReader} reads a section
 * that is not in memory as air. So residency is checked per SECTION. A
 * section the world cannot hold (outside its height, or one the generator
 * found absent - {@code ChunkStore.canContainSection}) is truly empty and is
 * walked through; any other missing section stops the walk rather than being
 * guessed at, since guessing "air" would put {@code /thru} inside a wall.</p>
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
        ChunkStore chunkStore = world.getChunkStore();
        SectionReader blocks = new SectionReader(chunkStore);

        Vector3d lastEmpty = null;

        for(double along = STEP; along <= maxDistance; along += STEP){
            int x = (int) Math.floor(origin.x() + direction.x() * along);
            int y = (int) Math.floor(origin.y() + direction.y() * along);
            int z = (int) Math.floor(origin.z() + direction.z() * along);

            if(!readable(chunkStore, blocks, x, y, z)){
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
        ChunkStore chunkStore = world.getChunkStore();
        SectionReader blocks = new SectionReader(chunkStore);

        boolean insideWall = false;

        for(double along = STEP; along <= maxDistance; along += STEP){
            int x = (int) Math.floor(origin.x() + direction.x() * along);
            int y = (int) Math.floor(origin.y() + direction.y() * along);
            int z = (int) Math.floor(origin.z() + direction.z() * along);

            if(!readable(chunkStore, blocks, x, y, z)){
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
            if(!readable(chunkStore, blocks, x, y + 1, z)){
                return null;
            }
            if(blocks.getBlock(x, y + 1, z) == BlockType.EMPTY_ID){
                return new Hit(new Vector3d(x + 0.5, y, z + 0.5), true);
            }
        }

        return null;
    }

    /**
     * Whether a read at that block tells the truth: its section is in memory,
     * or it is one the world cannot hold, which reads as empty and IS empty.
     * Loads nothing. {@link SectionReader} caches the sections it resolves, so
     * repeated steps inside one section cost a map lookup.
     */
    private static boolean readable(@Nonnull ChunkStore chunkStore, @Nonnull SectionReader blocks,
                                    int x, int y, int z){
        return blocks.hasStorageInMemory(x, y, z)
                || !chunkStore.canContainSection(ChunkUtil.chunkCoordinate(x),
                        ChunkUtil.chunkCoordinate(y), ChunkUtil.chunkCoordinate(z));
    }
}
