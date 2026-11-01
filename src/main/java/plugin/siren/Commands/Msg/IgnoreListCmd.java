package plugin.siren.Commands.Msg;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.ECS.Components.SirenPlayerComponent;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.Data.PlayerRecord;
import plugin.siren.Utils.PlayerIndex;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.Set;
import java.util.UUID;

/**
 * Lists who you are ignoring.
 *
 * <p>Names are resolved from the player index at display time rather than
 * stored alongside the UUID, so somebody who renamed since being ignored is
 * still shown under the name they use now - otherwise the list would name
 * people who appear not to exist.</p>
 */
public class IgnoreListCmd extends AbstractPlayerCommand {

    public IgnoreListCmd(){
        super("ignorelist", "server.commands.sirenscommands.ignorelist.desc");

        addAliases("ignored", "blocklist");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.ignorelist"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADVENTURER);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        if(playerRef.getUuid() != null){
            AfkManager.markActive(playerRef.getUuid());
        }

        SirenPlayerComponent siren = store.ensureAndGetComponent(ref, SirenPlayerComponent.getComponentType());
        if(siren == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.ignore.failed"));
            return;
        }

        Set<UUID> ignored = siren.getIgnored();
        if(ignored.isEmpty()){
            context.sendMessage(Text.line("server.commands.sirenscommands.ignorelist.empty"));
            return;
        }

        context.sendMessage(Message.translation("server.commands.sirenscommands.ignorelist.header")
                .param("count", ignored.size())
                .color(Text.CYAN)
                .bold(true));

        for(UUID uuid : ignored){
            PlayerRecord record = PlayerIndex.get(uuid);
            String name = record != null && record.getUsername() != null
                    ? record.getUsername()
                    : uuid.toString();

            context.sendMessage(Message.translation("server.commands.sirenscommands.ignorelist.entry")
                    .param("username", name)
                    .color(Text.ACCENT));
        }
    }
}
