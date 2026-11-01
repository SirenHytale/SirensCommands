package plugin.siren.Commands.Home;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.STRING;

/**
 * Deletes one of your homes.
 *
 * <p>Bare {@code /delhome} drops the default name {@code /sethome} saves
 * under, so a player who only ever kept one home can drop it without
 * remembering what it was called; {@code /delhome <name>} is a usage variant
 * with a real positional argument.</p>
 */
public class DelHomeCmd extends AbstractPlayerCommand {

    public DelHomeCmd(){
        super("delhome", "server.commands.sirenscommands.delhome.desc");

        addAliases("removehome");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.delhome"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_BUILDER);

        addUsageVariant(new DelHomeNamedCmd());
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        Homes.delete(context, store, ref, playerRef, SetHomeCmd.DEFAULT_HOME);
    }

    /**
     * {@code /delhome <name>}.
     */
    private static class DelHomeNamedCmd extends AbstractPlayerCommand {

        @Nonnull
        private final RequiredArg<String> nameArg =
                withRequiredArg("name", "server.commands.sirenscommands.delhome.name.desc", STRING);

        DelHomeNamedCmd(){
            super("server.commands.sirenscommands.delhome.desc");
        }

        @Override
        protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                               @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
            Homes.delete(context, store, ref, playerRef, nameArg.get(context));
        }
    }
}
