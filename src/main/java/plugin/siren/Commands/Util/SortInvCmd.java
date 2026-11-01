package plugin.siren.Commands.Util;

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
 * Merges and alphabetizes your storage.
 *
 * <p>The same thing {@code /condense sort} does. It exists as its own command
 * because {@code /sortinv} is what players reach for, and the sub-command form
 * is what the tier rule wants - having both costs one class.</p>
 */
public class SortInvCmd extends AbstractPlayerCommand {

    public SortInvCmd(){
        super("sortinv", "server.commands.sirenscommands.sortinv.desc");

        addAliases("sort", "tidy");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.sortinv"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_BUILDER);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        CondenseCmd.run(context, store, ref, playerRef, true);
    }
}
