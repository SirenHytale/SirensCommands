package plugin.siren.Utils;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import plugin.siren.SirensCommands;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * How many homes a player may keep, and how they get to one.
 *
 * <p>The limit is a permission ladder rather than a config number per rank:
 * a server owner grants {@code sirenscommands.homes.5} to a rank and that rank
 * gets five, with no mod-side list of ranks to keep in step with the
 * permissions plugin.</p>
 */
public final class HomeManager {

    /** The permission prefix a numeric home allowance hangs off. */
    public static final String PERMISSION_PREFIX = "sirenscommands.homes.";

    private HomeManager(){
    }

    /**
     * How many homes this player is allowed.
     *
     * <p>Counts down from the configured ceiling and takes the first
     * permission that matches, so a player holding both
     * {@code sirenscommands.homes.3} and {@code sirenscommands.homes.10} gets
     * ten. A player with no numeric permission at all walks the whole ladder
     * - up to {@code ceiling - default} lookups - which is fine at the
     * shipped bounds and on the commands that call this, but is worth knowing
     * before raising {@code Homes-Max-Limit} into the hundreds.</p>
     *
     * @param playerRef The player.
     * @return their home allowance, never below the configured default.
     */
    public static int getHomeLimit(@Nonnull PlayerRef playerRef){
        var config = SirensCommands.getConfig();
        int fallback = config.getHomesDefaultLimit();
        int ceiling = config.getHomesMaxLimit();

        for(int limit = ceiling; limit > fallback; limit--){
            if(playerRef.hasPermission(PERMISSION_PREFIX + limit)){
                return limit;
            }
        }
        return fallback;
    }

    /**
     * Teleports a player to one of their homes.
     *
     * <p>Must be called on the player's world thread.</p>
     *
     * @param ref          The player's entity reference.
     * @param currentWorld The world they are in now.
     * @param home         The home to travel to.
     * @return {@code true} if the home's world still exists and the teleport
     *         was attached, {@code false} if the world has since been removed.
     */
    public static boolean travelTo(@Nonnull Ref<EntityStore> ref, @Nonnull World currentWorld, @Nonnull Home home){
        World destination = resolveWorld(home.getWorldName(), currentWorld);
        if(destination == null){
            return false;
        }

        TeleportUtil.teleportToPosition(ref, currentWorld, destination,
                new Vector3d(home.getX(), home.getY(), home.getZ()),
                new Rotation3f(home.getPitch(), home.getYaw(), home.getRoll()),
                "Home " + home.getName());
        return true;
    }

    /**
     * Finds the world a home was set in.
     *
     * @param worldName    The recorded world name.
     * @param currentWorld The player's current world, returned when the names
     *                     match so an unchanged world costs no lookup.
     * @return the world, or {@code null} if it no longer exists - a home in a
     *         deleted world is unreachable, and saying so beats teleporting the
     *         player somewhere arbitrary.
     */
    @Nullable
    private static World resolveWorld(@Nonnull String worldName, @Nonnull World currentWorld){
        if(worldName.equals(currentWorld.getName())){
            return currentWorld;
        }
        return Universe.get().getWorld(worldName);
    }
}
