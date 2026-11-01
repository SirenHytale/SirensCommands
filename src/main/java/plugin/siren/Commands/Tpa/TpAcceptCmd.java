package plugin.siren.Commands.Tpa;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.SirensCommands;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.TeleportUtil;
import plugin.siren.Utils.Text;
import plugin.siren.Utils.TpaManager;
import plugin.siren.Utils.WarmupManager;

import javax.annotation.Nonnull;
import java.util.UUID;

/**
 * Accepts the teleport request waiting on you.
 *
 * <p>Resolves who is actually moving from the request's direction, then either
 * teleports them straight away or starts a warmup if the owner configured
 * one.</p>
 */
public class TpAcceptCmd extends AbstractPlayerCommand {

    public TpAcceptCmd(){
        super("tpaccept", "server.commands.sirenscommands.tpaccept.desc");

        addAliases("tpyes");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.tpaccept"));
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
            context.sendMessage(Text.error("server.commands.sirenscommands.tpaccept.none"));
            return;
        }

        PlayerRef requester = Universe.get().getPlayer(request.getRequester());
        if(requester == null){
            context.sendMessage(Message.translation("server.commands.sirenscommands.tpa.requesterGone")
                    .param("username", request.getRequesterName())
                    .color(Text.ERROR));
            return;
        }

        // TO_TARGET is /tpa: the requester travels. TO_REQUESTER is /tpahere:
        // the player accepting travels.
        boolean requesterMoves = request.getDirection() == TpaManager.Direction.TO_TARGET;
        PlayerRef mover = requesterMoves ? requester : playerRef;
        PlayerRef destination = requesterMoves ? playerRef : requester;

        UUID moverUuid = mover.getUuid();
        UUID destinationUuid = destination.getUuid();
        if(moverUuid == null || destinationUuid == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.tpa.failed"));
            return;
        }

        context.sendMessage(Message.translation("server.commands.sirenscommands.tpaccept.accepted")
                .param("username", requester.getUsername())
                .color(Text.SUCCESS));
        requester.sendMessage(Message.translation("server.commands.sirenscommands.tpa.accepted")
                .param("username", playerRef.getUsername())
                .color(Text.SUCCESS));

        int warmup = SirensCommands.getConfig().getTpaWarmupSeconds();
        if(warmup <= 0){
            teleport(mover, moverUuid, destinationUuid, destination.getUsername());
            return;
        }

        startWarmup(mover, moverUuid, destinationUuid, destination.getUsername(), warmup);
    }

    /**
     * Teleports the mover now.
     */
    private static void teleport(@Nonnull PlayerRef mover, @Nonnull UUID moverUuid,
                                 @Nonnull UUID destinationUuid, @Nonnull String destinationName){
        TeleportUtil.teleportToPlayer(moverUuid, destinationUuid, TpaManager.HISTORY_REASON, success -> {
            if(success){
                mover.sendMessage(Message.translation("server.commands.sirenscommands.tpa.teleported")
                        .param("username", destinationName)
                        .color(Text.SUCCESS));
            } else {
                mover.sendMessage(Text.error("server.commands.sirenscommands.tpa.targetGone"));
            }
        });
    }

    /**
     * Starts the stand-still countdown.
     *
     * <p>The mover's starting position has to be read on the mover's own world
     * thread, which is not necessarily the thread this command is running on -
     * on a {@code /tpahere} the mover is the person who typed
     * {@code /tpaccept}, but on a {@code /tpa} it is the requester, who may be
     * in another world entirely.</p>
     */
    private static void startWarmup(@Nonnull PlayerRef mover, @Nonnull UUID moverUuid,
                                    @Nonnull UUID destinationUuid, @Nonnull String destinationName,
                                    int warmupSeconds){
        Ref<EntityStore> moverRef = mover.getReference();
        if(moverRef == null || !moverRef.isValid()){
            mover.sendMessage(Text.error("server.commands.sirenscommands.tpa.failed"));
            return;
        }

        var moverStore = moverRef.getStore();
        World moverWorld = moverStore.getExternalData().getWorld();

        moverWorld.execute(() -> {
            TransformComponent transform = moverStore.getComponent(moverRef, TransformComponent.getComponentType());
            if(transform == null){
                mover.sendMessage(Text.error("server.commands.sirenscommands.tpa.failed"));
                return;
            }

            var position = transform.getPosition();
            WarmupManager.start(moverUuid, destinationUuid, destinationName, warmupSeconds,
                    position.x(), position.y(), position.z());

            mover.sendMessage(Message.translation("server.commands.sirenscommands.tpa.warmup")
                    .param("seconds", warmupSeconds)
                    .color(Text.CYAN));
        });
    }
}
