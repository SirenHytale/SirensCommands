package plugin.siren.Commands.Util;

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
import plugin.siren.Utils.TeleportUtil;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.UUID;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.PLAYER_REF;

/**
 * Pulls one player to you, with no request and no waiting.
 *
 * <p>Vanilla spells this {@code /tp <player> <player>}, which means naming
 * yourself as the destination. This is the one-word form, and unlike
 * {@code /tpahere} it does not ask - it is the staff version.</p>
 */
public class TpHereCmd extends AbstractPlayerCommand {

    @Nonnull
    private final RequiredArg<PlayerRef> targetArg =
            withRequiredArg("player", "server.commands.sirenscommands.tphere.player.desc", PLAYER_REF);

    public TpHereCmd(){
        super("tphere", "server.commands.sirenscommands.tphere.desc");

        addAliases("summon", "bring");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.tphere"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_WORLD_EDITOR);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        PlayerRef target = targetArg.get(context);

        UUID selfUuid = playerRef.getUuid();
        UUID targetUuid = target.getUuid();
        if(selfUuid == null || targetUuid == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.tphere.failed"));
            return;
        }

        if(selfUuid.equals(targetUuid)){
            context.sendMessage(Text.error("server.commands.sirenscommands.tphere.self"));
            return;
        }

        TeleportUtil.teleportToPlayer(targetUuid, selfUuid, "Siren tphere", success -> {
            if(!success){
                context.sendMessage(Text.error("server.commands.sirenscommands.tphere.failed"));
                return;
            }

            context.sendMessage(Message.translation("server.commands.sirenscommands.tphere.summoned")
                    .param("username", target.getUsername())
                    .color(Text.SUCCESS));

            target.sendMessage(Message.translation("server.commands.sirenscommands.tphere.summonedYou")
                    .param("username", playerRef.getUsername())
                    .color(Text.CYAN));
        });
    }
}
