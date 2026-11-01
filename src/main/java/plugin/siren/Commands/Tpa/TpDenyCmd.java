package plugin.siren.Commands.Tpa;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.Text;
import plugin.siren.Utils.TpaManager;

import javax.annotation.Nonnull;
import java.util.UUID;

/**
 * Turns down the teleport request waiting on you.
 *
 * <p>The requester is told, rather than left watching a request quietly time
 * out - a refusal they can see is more useful than silence.</p>
 */
public class TpDenyCmd extends AbstractPlayerCommand {

    public TpDenyCmd(){
        super("tpdeny", "server.commands.sirenscommands.tpdeny.desc");

        addAliases("tpno", "tpadeny");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.tpdeny"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADVENTURER);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        UUID uuid = playerRef.getUuid();
        if(uuid == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.tpa.failed"));
            return;
        }

        AfkManager.markActive(uuid);

        TpaManager.Request request = TpaManager.consume(uuid);
        if(request == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.tpdeny.none"));
            return;
        }

        context.sendMessage(Message.translation("server.commands.sirenscommands.tpdeny.denied")
                .param("username", request.getRequesterName())
                .color(Text.CYAN));

        PlayerRef requester = Universe.get().getPlayer(request.getRequester());
        if(requester != null){
            requester.sendMessage(Message.translation("server.commands.sirenscommands.tpdeny.notified")
                    .param("username", playerRef.getUsername())
                    .color(Text.ERROR));
        }
    }
}
