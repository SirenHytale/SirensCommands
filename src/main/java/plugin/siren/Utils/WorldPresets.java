package plugin.siren.Utils;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.WorldConfig;
import plugin.siren.SirensCommands;
import plugin.siren.Utils.Config.WorldPreset;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Applying {@link WorldPreset}s to worlds, for {@code /worldpreset} and for
 * {@code /lockdown}.
 *
 * <p>Every write happens on the target world's own thread ({@code World} is an
 * {@code Executor}), the thread the engine's own readers of these settings run
 * on, and the world config is marked changed so the engine saves it with the
 * world. That also means a preset outlives a restart, like the same change made
 * through vanilla's {@code /world config} commands.</p>
 */
public final class WorldPresets {

    private static final String LANG = "server.commands.sirenscommands.worldpreset.";

    private WorldPresets(){
    }

    /** @return the configured preset with this name (any case), or {@code null}. */
    @Nullable
    public static WorldPreset find(@Nonnull String name){
        String wanted = name.strip();
        for(WorldPreset preset : SirensCommands.getConfig().getWorldPresets()){
            if(preset != null && preset.getName() != null && preset.getName().equalsIgnoreCase(wanted)){
                return preset;
            }
        }
        return null;
    }

    /** @return the names of every configured preset, in config order. */
    @Nonnull
    public static List<String> names(){
        List<String> names = new ArrayList<>();
        for(WorldPreset preset : SirensCommands.getConfig().getWorldPresets()){
            if(preset != null && preset.getName() != null && !preset.getName().isBlank()){
                names.add(preset.getName());
            }
        }
        return names;
    }

    /**
     * Applies a preset to one world.
     *
     * @return a future completing, after the write, with the world's values
     *         from BEFORE it for exactly the settings the preset sets
     *         ({@code Name} = the world's name) - what restoring needs. It
     *         completes with {@code null} if the world was gone by then.
     */
    @Nonnull
    public static CompletableFuture<WorldPreset> apply(@Nonnull World world, @Nonnull WorldPreset preset){
        try {
            return CompletableFuture.supplyAsync(() -> applyNow(world, preset), world);
        } catch(RuntimeException e){
            // World.execute throws, rather than queueing, once a world has
            // stopped taking tasks; it can still report itself alive then.
            return CompletableFuture.failedFuture(e);
        }
    }

    @Nullable
    private static WorldPreset applyNow(@Nonnull World world, @Nonnull WorldPreset preset){
        if(!world.isAlive()){
            return null;
        }
        WorldConfig config = world.getWorldConfig();
        WorldPreset before = new WorldPreset(world.getName(), null,
                preset.getPvp() == null ? null : config.isPvpEnabled(),
                preset.getFallDamage() == null ? null : config.isFallDamageEnabled(),
                preset.getNpcSpawning() == null ? null : config.isSpawningNPC(),
                preset.getFreezeNpcs() == null ? null : config.isAllNPCFrozen(),
                preset.getTimePaused() == null ? null : config.isGameTimePaused(),
                preset.getSeasonalLooks() == null ? null : config.isSeasonalModelAttachmentsEnabled());
        write(world, preset);
        return before;
    }

    /**
     * Writes the set fields of {@code values} into the world's config. World
     * thread only.
     */
    private static void write(@Nonnull World world, @Nonnull WorldPreset values){
        WorldConfig config = world.getWorldConfig();
        if(values.getPvp() != null){
            config.setPvpEnabled(values.getPvp());
        }
        if(values.getFallDamage() != null){
            config.setFallDamageEnabled(values.getFallDamage());
        }
        if(values.getNpcSpawning() != null){
            config.setSpawningNPC(values.getNpcSpawning());
        }
        if(values.getFreezeNpcs() != null){
            config.setIsAllNPCFrozen(values.getFreezeNpcs());
        }
        if(values.getTimePaused() != null){
            // WorldTimeResource notices the change on its next tick and sends
            // every player in the world the new time state.
            config.setGameTimePaused(values.getTimePaused());
        }
        boolean seasonalChanged = values.getSeasonalLooks() != null
                && values.getSeasonalLooks() != config.isSeasonalModelAttachmentsEnabled();
        if(values.getSeasonalLooks() != null){
            config.setSeasonalModelAttachmentsEnabled(values.getSeasonalLooks());
        }
        config.markChanged();

        if(seasonalChanged){
            Seasons.refreshLooks();
        }
    }

    /**
     * Puts one world's recorded settings back.
     *
     * @return a future completing with whether the world was there to restore.
     */
    @Nonnull
    public static CompletableFuture<Boolean> restore(@Nonnull WorldPreset snapshot){
        World world = snapshot.getName() == null ? null : Universe.get().getWorld(snapshot.getName());
        if(world == null || !world.isAlive()){
            return CompletableFuture.completedFuture(false);
        }
        try {
            return CompletableFuture.supplyAsync(() -> {
                if(!world.isAlive()){
                    return false;
                }
                write(world, snapshot);
                return true;
            }, world);
        } catch(RuntimeException e){
            // Shutting down: same as not loaded.
            return CompletableFuture.completedFuture(false);
        }
    }

    /**
     * One line naming what a preset sets, for {@code /worldpreset} and the
     * lockdown announcement to staff: "PvP off, fall damage off, ...".
     */
    @Nonnull
    public static Message describe(@Nonnull WorldPreset preset){
        Message line = Message.empty();
        boolean first = true;
        first = part(line, first, "pvp", preset.getPvp());
        first = part(line, first, "fallDamage", preset.getFallDamage());
        first = part(line, first, "npcSpawning", preset.getNpcSpawning());
        first = part(line, first, "freezeNpcs", preset.getFreezeNpcs());
        first = part(line, first, "timePaused", preset.getTimePaused());
        first = part(line, first, "seasonalLooks", preset.getSeasonalLooks());
        if(first){
            line.insert(Message.translation(LANG + "setting.none").color(Text.MUTED));
        }
        return line;
    }

    private static boolean part(@Nonnull Message line, boolean first, @Nonnull String key, @Nullable Boolean value){
        if(value == null){
            return first;
        }
        if(!first){
            line.insert(Message.raw(", ").color(Text.MUTED));
        }
        line.insert(Message.translation(LANG + "setting." + key + (value ? ".on" : ".off")).color(Text.ACCENT));
        return false;
    }
}
