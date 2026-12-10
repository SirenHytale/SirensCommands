package plugin.siren.Commands.Admin;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.SirensCommands;
import plugin.siren.Utils.Config.WorldPreset;
import plugin.siren.Utils.Text;
import plugin.siren.Utils.WorldPresets;

import javax.annotation.Nonnull;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.STRING;
import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.WORLD;

/**
 * Named world-setting presets for admins.
 *
 * <ul>
 *   <li>{@code /worldpreset} - lists the presets and what each one sets.</li>
 *   <li>{@code /worldpreset <name>} - applies one to the world you are in.</li>
 *   <li>{@code /worldpreset <name> <world>} - applies one to a named world;
 *       works from the console.</li>
 * </ul>
 *
 * <p>Presets live in {@code World-Presets} in the config (see
 * {@link WorldPreset} for what one can hold). A change is saved with the world,
 * like the same change made through vanilla's world config commands, so it
 * stays until another preset or command changes it back.</p>
 */
public class WorldPresetCmd extends CommandBase {

    static final String LANG = "server.commands.sirenscommands.worldpreset.";

    public WorldPresetCmd(){
        super("worldpreset", "server.commands.sirenscommands.worldpreset.desc");

        addAliases("wpreset", "worldpresets");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.worldpreset"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADMIN);

        addUsageVariant(new ApplyHereCmd());
        addUsageVariant(new ApplyToWorldCmd());
    }

    @Override
    protected void executeSync(@Nonnull CommandContext context){
        WorldPreset[] presets = SirensCommands.getConfig().getWorldPresets();
        if(presets.length == 0){
            context.sendMessage(Text.line(LANG + "none"));
            return;
        }

        context.sendMessage(Text.header(LANG + "header"));
        for(WorldPreset preset : presets){
            if(preset == null || preset.getName() == null || preset.getName().isBlank()){
                continue;
            }
            Message line = Message.empty();
            line.insert(Message.raw(preset.getName()).color(Text.CYAN).bold(true));
            line.insert(Message.raw(" - ").color(Text.MUTED));
            line.insert(WorldPresets.describe(preset));
            context.sendMessage(line);
            if(!preset.getDescription().isBlank()){
                context.sendMessage(Message.raw("  " + preset.getDescription()).color(Text.MUTED));
            }
        }

        String lockdownPreset = SirensCommands.getConfig().getLockdownWorldPreset();
        if(!lockdownPreset.isEmpty()){
            context.sendMessage(Message.translation(LANG + "lockdownUses")
                    .param("preset", lockdownPreset)
                    .color(Text.MUTED));
        }
        context.sendMessage(Text.line(LANG + "usage"));
    }

    /**
     * Applies {@code name} to {@code world} and reports back to the sender.
     */
    static void applyAndReport(@Nonnull CommandContext context, @Nonnull String name, @Nonnull World world){
        WorldPreset preset = WorldPresets.find(name);
        if(preset == null){
            context.sendMessage(Message.translation(LANG + "unknown")
                    .param("preset", name.strip())
                    .param("presets", String.join(", ", WorldPresets.names()))
                    .color(Text.ERROR));
            return;
        }
        if(preset.isEmpty()){
            context.sendMessage(Message.translation(LANG + "empty")
                    .param("preset", preset.getName())
                    .color(Text.ERROR));
            return;
        }

        WorldPresets.apply(world, preset).whenComplete((before, failure) -> {
            if(failure != null){
                SirensCommands.LOGGER.atWarning().withCause(failure)
                        .log("Applying world preset " + preset.getName() + " to " + world.getName() + " failed");
                context.sendMessage(Message.translation(LANG + "failed")
                        .param("preset", preset.getName())
                        .param("world", world.getName())
                        .color(Text.ERROR));
                return;
            }
            if(before == null){
                context.sendMessage(Message.translation(LANG + "worldGone")
                        .param("world", world.getName())
                        .color(Text.ERROR));
                return;
            }
            Message done = Message.translation(LANG + "applied")
                    .param("preset", preset.getName())
                    .param("world", world.getName())
                    .color(Text.SUCCESS);
            context.sendMessage(done);
            context.sendMessage(WorldPresets.describe(preset));
            SirensCommands.LOGGER.atInfo().log("World preset " + preset.getName() + " applied to " + world.getName());
        });
    }

    /** {@code /worldpreset <name>} - the sender's own world. */
    private static class ApplyHereCmd extends AbstractPlayerCommand {

        @Nonnull
        private final RequiredArg<String> nameArg =
                withRequiredArg("preset", "server.commands.sirenscommands.worldpreset.preset.desc", STRING);

        ApplyHereCmd(){
            super("server.commands.sirenscommands.worldpreset.here.desc");
        }

        @Override
        protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                               @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
            applyAndReport(context, nameArg.get(context), world);
        }
    }

    /** {@code /worldpreset <name> <world>} - a named world, from anywhere. */
    private static class ApplyToWorldCmd extends CommandBase {

        @Nonnull
        private final RequiredArg<String> nameArg =
                withRequiredArg("preset", "server.commands.sirenscommands.worldpreset.preset.desc", STRING);
        @Nonnull
        private final RequiredArg<World> worldArg =
                withRequiredArg("world", "server.commands.sirenscommands.worldpreset.world.desc", WORLD);

        ApplyToWorldCmd(){
            super("server.commands.sirenscommands.worldpreset.there.desc");
        }

        @Override
        protected void executeSync(@Nonnull CommandContext context){
            applyAndReport(context, nameArg.get(context), worldArg.get(context));
        }
    }
}
