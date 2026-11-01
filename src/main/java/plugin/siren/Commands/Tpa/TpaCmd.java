package plugin.siren.Commands.Tpa;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.SirensCommands;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.MessageManager;
import plugin.siren.Utils.Text;
import plugin.siren.Utils.TpaManager;

import javax.annotation.Nonnull;
import java.util.UUID;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.PLAYER_REF;

/**
 * Asks another player for permission to teleport to them.
 *
 * <p>Vanilla {@code /tp <player>} is instant and sits behind a staff
 * permission, so on an ordinary server there is no way for two players to meet
 * up. This is the consenting version of that.</p>
 */
public class TpaCmd extends AbstractPlayerCommand {

    @Nonnull
    private final RequiredArg<PlayerRef> targetArg =
            withRequiredArg("player", "server.commands.sirenscommands.tpa.player.desc", PLAYER_REF);

    public TpaCmd(){
        super("tpa", "server.commands.sirenscommands.tpa.desc");

        addAliases("tpask");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.tpa"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADVENTURER);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        submit(context, playerRef, targetArg.get(context), TpaManager.Direction.TO_TARGET);
    }

    /**
     * Files a teleport request and tells everybody involved.
     *
     * <p>Shared with {@link TpaHereCmd} - the two commands differ only in which
     * way the teleport would travel, and the messages are keyed off that.</p>
     *
     * @param context   The command context.
     * @param requester The player asking.
     * @param target    The player being asked.
     * @param direction Which way the teleport would go.
     */
    static void submit(@Nonnull CommandContext context, @Nonnull PlayerRef requester,
                       @Nonnull PlayerRef target, @Nonnull TpaManager.Direction direction){
        UUID requesterUuid = requester.getUuid();
        UUID targetUuid = target.getUuid();
        if(requesterUuid == null || targetUuid == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.tpa.failed"));
            return;
        }

        if(requesterUuid.equals(targetUuid)){
            context.sendMessage(Text.error("server.commands.sirenscommands.tpa.self"));
            return;
        }

        AfkManager.markActive(requesterUuid);

        // A request is a message with a teleport attached - somebody ignored
        // in chat does not get to keep ringing the doorbell instead. Refused
        // with the generic failure line so the ignore is not confirmable.
        if(MessageManager.isIgnoring(targetUuid, requesterUuid)){
            context.sendMessage(Text.error("server.commands.sirenscommands.tpa.failed"));
            return;
        }

        int expiry = SirensCommands.getConfig().getTpaExpirySeconds();
        TpaManager.Request displaced = TpaManager.submit(targetUuid, requesterUuid,
                requester.getUsername(), direction, expiry);

        // Tell whoever just lost their place in the queue. Silently dropping
        // their request would leave them waiting on an answer that can no
        // longer arrive.
        if(displaced != null && !displaced.getRequester().equals(requesterUuid)){
            PlayerRef displacedRef = Universe.get().getPlayer(displaced.getRequester());
            if(displacedRef != null){
                displacedRef.sendMessage(Message.translation("server.commands.sirenscommands.tpa.displaced")
                        .param("username", target.getUsername())
                        .color(Text.MUTED));
            }
        }

        boolean here = direction == TpaManager.Direction.TO_REQUESTER;

        target.sendMessage(Message.translation(here
                        ? "server.commands.sirenscommands.tpa.incomingHere"
                        : "server.commands.sirenscommands.tpa.incoming")
                .param("username", requester.getUsername())
                .color(Text.CYAN));
        target.sendMessage(Message.translation("server.commands.sirenscommands.tpa.incomingHint")
                .param("seconds", expiry)
                .color(Text.MUTED));

        context.sendMessage(Message.translation("server.commands.sirenscommands.tpa.sent")
                .param("username", target.getUsername())
                .param("seconds", expiry)
                .color(Text.SUCCESS));
    }
}
