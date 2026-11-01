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
import plugin.siren.Utils.WarmupManager;

import javax.annotation.Nonnull;
import java.util.UUID;

/**
 * Withdraws a request you sent, or abandons a warmup you are standing through.
 *
 * <p>Both are "the teleport I set in motion, stop it", so one command covers
 * both rather than making the player remember which stage it reached.</p>
 */
public class TpCancelCmd extends AbstractPlayerCommand {

    public TpCancelCmd(){
        super("tpcancel", "server.commands.sirenscommands.tpcancel.desc");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.tpcancel"));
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

        // The warmup is checked first because it is the later stage: somebody
        // mid-countdown who types /tpcancel means the countdown.
        if(WarmupManager.cancel(uuid) != null){
            context.sendMessage(Text.line("server.commands.sirenscommands.tpcancel.warmup"));
            return;
        }

        UUID targetUuid = TpaManager.cancelFrom(uuid);
        if(targetUuid == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.tpcancel.none"));
            return;
        }

        PlayerRef target = Universe.get().getPlayer(targetUuid);
        String targetName = target != null ? target.getUsername() : "?";

        context.sendMessage(Message.translation("server.commands.sirenscommands.tpcancel.cancelled")
                .param("username", targetName)
                .color(Text.CYAN));

        if(target != null){
            target.sendMessage(Message.translation("server.commands.sirenscommands.tpcancel.notified")
                    .param("username", playerRef.getUsername())
                    .color(Text.MUTED));
        }
    }
}
