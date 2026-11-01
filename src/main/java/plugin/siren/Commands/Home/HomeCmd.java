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
 * Travels to one of your homes.
 *
 * <p>Four shapes, resolved by the command tree in this order:</p>
 * <ul>
 *   <li>{@code /home} - your default home, for the player who only keeps one</li>
 *   <li>{@code /home list} - what you have</li>
 *   <li>{@code /home delete <name>} - get rid of one</li>
 *   <li>{@code /home <name>} - travel to a named home</li>
 * </ul>
 *
 * <p>{@code list} and {@code delete} are sub-commands rather than switches, so
 * there is no flag syntax to learn. They are also refused as home names by
 * {@link SetHomeCmd}, since a home called {@code list} could never be reached -
 * the tree would match the sub-command first.</p>
 */
public class HomeCmd extends AbstractPlayerCommand {

    public HomeCmd(){
        super("home", "server.commands.sirenscommands.home.desc");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.home"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_BUILDER);

        addSubCommand(new HomeListCmd());
        addSubCommand(new HomeDeleteCmd());

        // The positional variant is added last so the two keyword sub-commands
        // above win the match when a player types them.
        addUsageVariant(new HomeGoCmd());
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        Homes.travel(context, store, ref, playerRef, world, SetHomeCmd.DEFAULT_HOME);
    }

    /**
     * {@code /home <name>}.
     */
    private static class HomeGoCmd extends AbstractPlayerCommand {

        @Nonnull
        private final RequiredArg<String> nameArg =
                withRequiredArg("name", "server.commands.sirenscommands.home.name.desc", STRING);

        HomeGoCmd(){
            super("server.commands.sirenscommands.home.named.desc");
        }

        @Override
        protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                               @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
            Homes.travel(context, store, ref, playerRef, world, nameArg.get(context));
        }
    }

    /**
     * {@code /home list}.
     */
    private static class HomeListCmd extends AbstractPlayerCommand {

        HomeListCmd(){
            super("list", "server.commands.sirenscommands.home.list.desc");
            addAliases("ls");
        }

        @Override
        protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                               @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
            Homes.list(context, store, ref, playerRef);
        }
    }

    /**
     * {@code /home delete <name>}.
     */
    private static class HomeDeleteCmd extends AbstractPlayerCommand {

        @Nonnull
        private final RequiredArg<String> nameArg =
                withRequiredArg("name", "server.commands.sirenscommands.delhome.name.desc", STRING);

        HomeDeleteCmd(){
            super("delete", "server.commands.sirenscommands.home.delete.desc");
            addAliases("remove", "del");
        }

        @Override
        protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                               @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
            Homes.delete(context, store, ref, playerRef, nameArg.get(context));
        }
    }
}
