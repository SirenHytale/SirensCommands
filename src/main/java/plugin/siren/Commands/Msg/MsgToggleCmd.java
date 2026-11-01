package plugin.siren.Commands.Msg;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.ECS.Components.SirenPlayerComponent;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.MessageManager;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.UUID;

/**
 * Turns private messages on or off for yourself.
 *
 * <p>A toggle rather than an on/off argument: the player already knows which
 * state they are in, and the confirmation says which state they moved to.</p>
 */
public class MsgToggleCmd extends AbstractPlayerCommand {

    public MsgToggleCmd(){
        super("msgtoggle", "server.commands.sirenscommands.msgtoggle.desc");

        addAliases("dnd");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.msgtoggle"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADVENTURER);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        UUID uuid = playerRef.getUuid();
        if(uuid == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.msg.failed"));
            return;
        }

        AfkManager.markActive(uuid);

        SirenPlayerComponent siren = store.ensureAndGetComponent(ref, SirenPlayerComponent.getComponentType());
        if(siren == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.msg.failed"));
            return;
        }

        boolean accepts = !siren.acceptsMessages();

        // Component first, then the cache. Both are on this thread, so they
        // cannot be seen apart; writing the persisted copy first means a
        // failure leaves the cache agreeing with the file rather than ahead
        // of it.
        siren.setAcceptsMessages(accepts);
        MessageManager.setAcceptsMessages(uuid, accepts);

        context.sendMessage(accepts
                ? Text.success("server.commands.sirenscommands.msgtoggle.on")
                : Text.line("server.commands.sirenscommands.msgtoggle.off"));
    }
}
