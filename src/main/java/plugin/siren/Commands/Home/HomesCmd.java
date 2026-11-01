package plugin.siren.Commands.Home;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;

/**
 * Lists your homes.
 *
 * <p>The same thing {@code /home list} does. It exists as its own command
 * because {@code /homes} is what players reach for, and the sub-command form
 * is what the tier rule wants - having both costs one class.</p>
 */
public class HomesCmd extends AbstractPlayerCommand {

    public HomesCmd(){
        super("homes", "server.commands.sirenscommands.homes.desc");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.homes"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_BUILDER);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        Homes.list(context, store, ref, playerRef);
    }
}
