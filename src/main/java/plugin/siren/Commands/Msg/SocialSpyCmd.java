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
 * Shows a staff member every private message sent on the server.
 *
 * <p>Gated twice on purpose: the command sits in the ServerEditor group so it
 * is not even visible to ordinary players, and it additionally requires an
 * explicit permission node so an owner can hand it to a moderator without
 * handing over the rest of that group.</p>
 *
 * <p>The watcher never sees their own conversations twice - see
 * {@link Whisper}.</p>
 */
public class SocialSpyCmd extends AbstractPlayerCommand {

    public SocialSpyCmd(){
        super("socialspy", "server.commands.sirenscommands.socialspy.desc");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.socialspy"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_SERVER_EDITOR);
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

        boolean spying = !siren.hasSocialSpy();

        siren.setSocialSpy(spying);
        MessageManager.setSocialSpy(uuid, spying);

        context.sendMessage(spying
                ? Text.success("server.commands.sirenscommands.socialspy.on")
                : Text.line("server.commands.sirenscommands.socialspy.off"));
    }
}
