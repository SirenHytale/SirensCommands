package plugin.siren.Commands.Moderation;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import plugin.siren.Utils.ChatModeration;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;

/**
 * Refuses new connections from anyone without the bypass permission.
 *
 * <p>Different from {@code /maxplayers 0}, which would also lock out staff and
 * reads to a player as a full server rather than a closed one. Players already
 * online are left alone: a maintenance lock is about stopping new arrivals,
 * and throwing everybody out is {@code /kick}'s job.</p>
 *
 * <p>Persisted, so a restart during maintenance does not quietly reopen the
 * doors.</p>
 */
public class LockdownCmd extends CommandBase {

    public LockdownCmd(){
        super("lockdown", "server.commands.sirenscommands.lockdown.desc");

        addAliases("maintenance");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.lockdown"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADMIN);
    }

    @Override
    protected void executeSync(@Nonnull CommandContext context){
        boolean locked = ChatModeration.toggleLockdown();

        Message announcement = locked
                ? Message.translation("server.commands.sirenscommands.lockdown.on").color(Text.ERROR)
                : Message.translation("server.commands.sirenscommands.lockdown.off").color(Text.SUCCESS);

        for(PlayerRef playerRef : Universe.get().getPlayers()){
            playerRef.sendMessage(announcement);
        }

        if(!context.isPlayer()){
            context.sendMessage(announcement);
        }
    }
}
