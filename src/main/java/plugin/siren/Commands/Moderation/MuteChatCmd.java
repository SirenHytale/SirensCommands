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
 * Locks public chat for everyone without the bypass permission.
 *
 * <p>A toggle rather than an on/off argument - the state is server-wide and
 * the confirmation says which way it just moved.</p>
 */
public class MuteChatCmd extends CommandBase {

    public MuteChatCmd(){
        super("mutechat", "server.commands.sirenscommands.mutechat.desc");

        addAliases("chatlock", "lockchat");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.mutechat"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_SERVER_EDITOR);
    }

    @Override
    protected void executeSync(@Nonnull CommandContext context){
        boolean locked = ChatModeration.toggleChatLocked();

        Message announcement = locked
                ? Message.translation("server.commands.sirenscommands.mutechat.announceLocked").color(Text.ERROR)
                : Message.translation("server.commands.sirenscommands.mutechat.announceUnlocked").color(Text.SUCCESS);

        // Announced rather than confirmed privately: everybody needs to know
        // why their messages stopped arriving.
        for(PlayerRef playerRef : Universe.get().getPlayers()){
            playerRef.sendMessage(announcement);
        }

        if(!context.isPlayer()){
            context.sendMessage(announcement);
        }
    }
}
