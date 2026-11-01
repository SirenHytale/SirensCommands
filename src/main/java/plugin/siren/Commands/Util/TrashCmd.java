package plugin.siren.Commands.Util;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.Page;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.windows.ContainerWindow;
import com.hypixel.hytale.server.core.inventory.container.SimpleItemContainer;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;

/**
 * Opens a disposal container: whatever you put in is gone when you close it.
 *
 * <p>Backed by a throwaway {@link SimpleItemContainer} that nothing holds a
 * reference to, so its contents are collected as soon as the window closes -
 * the deletion needs no code of its own.</p>
 *
 * <p>A fresh container per invocation rather than one shared instance: two
 * players sharing a trash can would see each other's discards, and a player
 * could pull back what somebody else threw away.</p>
 */
public class TrashCmd extends AbstractPlayerCommand {

    /** Four rows of nine, the same shape as a player's storage. */
    private static final short CAPACITY = 36;

    public TrashCmd(){
        super("trash", "server.commands.sirenscommands.trash.desc");

        addAliases("disposal", "bin");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.trash"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_BUILDER);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        if(playerRef.getUuid() != null){
            AfkManager.markActive(playerRef.getUuid());
        }

        Player player = store.getComponent(ref, Player.getComponentType());
        if(player == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.trash.failed"));
            return;
        }

        ContainerWindow window = new ContainerWindow(new SimpleItemContainer(CAPACITY));

        if(!player.getPageManager().setPageWithWindows(ref, store, Page.Bench, true, window)){
            // Refused because another page is already open - saying so beats
            // a command that silently does nothing.
            context.sendMessage(Text.error("server.commands.sirenscommands.trash.busy"));
            return;
        }

        context.sendMessage(Text.line("server.commands.sirenscommands.trash.opened"));
    }
}
