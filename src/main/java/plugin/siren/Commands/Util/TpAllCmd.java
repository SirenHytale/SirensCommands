package plugin.siren.Commands.Util;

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
import plugin.siren.Utils.TeleportUtil;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.UUID;

/**
 * Pulls every online player to you.
 *
 * <p>Vanilla has this, buried at {@code /tp all} behind the same staff
 * permission; this is the top-level spelling. Everyone summoned keeps their
 * teleport history, so any of them can walk it back with vanilla
 * {@code /tp back}.</p>
 */
public class TpAllCmd extends AbstractPlayerCommand {

    public TpAllCmd(){
        super("tpall", "server.commands.sirenscommands.tpall.desc");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.tpall"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_WORLD_EDITOR);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        UUID selfUuid = playerRef.getUuid();
        if(selfUuid == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.tpall.failed"));
            return;
        }

        int summoned = 0;
        for(PlayerRef other : Universe.get().getPlayers()){
            UUID otherUuid = other.getUuid();
            if(otherUuid == null || otherUuid.equals(selfUuid)){
                continue;
            }

            // Each teleport resolves its own thread hops, so this loop only
            // starts them - the count below is how many were dispatched, not
            // how many have landed.
            TeleportUtil.teleportToPlayer(otherUuid, selfUuid, "Siren tpall", success -> {
                if(success){
                    other.sendMessage(Message.translation("server.commands.sirenscommands.tpall.summoned")
                            .param("username", playerRef.getUsername())
                            .color(Text.CYAN));
                }
            });
            summoned++;
        }

        context.sendMessage(summoned == 0
                ? Text.line("server.commands.sirenscommands.tpall.nobody")
                : Message.translation("server.commands.sirenscommands.tpall.summonedAll")
                        .param("count", summoned)
                        .color(Text.SUCCESS));
    }
}
