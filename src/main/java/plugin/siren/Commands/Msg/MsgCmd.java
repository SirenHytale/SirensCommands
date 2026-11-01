package plugin.siren.Commands.Msg;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.GREEDY_STRING;
import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.PLAYER_REF;

/**
 * Sends a private message to one player.
 *
 * <p>The engine has no player-to-player messaging at all - only {@code /say},
 * which broadcasts, and {@code /notify}, which toasts everybody - so this is
 * the whole feature rather than a shortcut over one.</p>
 */
public class MsgCmd extends AbstractPlayerCommand {

    @Nonnull
    private final RequiredArg<PlayerRef> targetArg =
            withRequiredArg("player", "server.commands.sirenscommands.msg.player.desc", PLAYER_REF);

    @Nonnull
    private final RequiredArg<String> messageArg =
            withRequiredArg("message", "server.commands.sirenscommands.msg.message.desc", GREEDY_STRING);

    public MsgCmd(){
        super("msg", "server.commands.sirenscommands.msg.desc");

        addAliases("tell", "whisper", "w", "pm");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.msg"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADVENTURER);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        Whisper.deliver(context, playerRef, targetArg.get(context), messageArg.get(context));
    }
}
