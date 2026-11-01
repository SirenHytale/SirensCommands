package plugin.siren.Commands.Msg;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.ECS.Components.SirenPlayerComponent;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.Data.PlayerRecord;
import plugin.siren.Utils.MessageManager;
import plugin.siren.Utils.PlayerIndex;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.Set;
import java.util.UUID;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.STRING;

/**
 * Starts hearing from a player again.
 */
public class UnignoreCmd extends AbstractPlayerCommand {

    @Nonnull
    private final RequiredArg<String> playerArg =
            withRequiredArg("player", "server.commands.sirenscommands.unignore.player.desc", STRING);

    public UnignoreCmd(){
        super("unignore", "server.commands.sirenscommands.unignore.desc");

        addAliases("unblock");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.unignore"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADVENTURER);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        UUID uuid = playerRef.getUuid();
        if(uuid == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.ignore.failed"));
            return;
        }

        AfkManager.markActive(uuid);

        String name = playerArg.get(context);
        PlayerRecord record = PlayerIndex.getByName(name);
        if(record == null || record.getUuid() == null){
            context.sendMessage(Message.translation("server.commands.sirenscommands.lookup.neverSeen")
                    .param("username", name)
                    .color(Text.ERROR));
            return;
        }

        UUID targetUuid;
        try {
            targetUuid = UUID.fromString(record.getUuid());
        } catch(IllegalArgumentException e){
            context.sendMessage(Text.error("server.commands.sirenscommands.ignore.failed"));
            return;
        }

        SirenPlayerComponent siren = store.ensureAndGetComponent(ref, SirenPlayerComponent.getComponentType());
        if(siren == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.ignore.failed"));
            return;
        }

        Set<UUID> ignored = siren.getIgnored();
        if(!ignored.remove(targetUuid)){
            context.sendMessage(Message.translation("server.commands.sirenscommands.unignore.notIgnored")
                    .param("username", String.valueOf(record.getUsername()))
                    .color(Text.MUTED));
            return;
        }

        siren.setIgnored(ignored);
        MessageManager.setIgnored(uuid, ignored);

        context.sendMessage(Message.translation("server.commands.sirenscommands.unignore.removed")
                .param("username", String.valueOf(record.getUsername()))
                .color(Text.SUCCESS));
    }
}
