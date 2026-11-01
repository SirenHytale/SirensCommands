package plugin.siren.Commands.Msg;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.Utils.MessageManager;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.UUID;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.GREEDY_STRING;

/**
 * Replies to whoever last exchanged a private message with you.
 *
 * <p>The whole point is not having to retype a name mid-conversation, so the
 * two failure modes are distinguished: never having had a conversation reads
 * differently from the other person having logged off.</p>
 */
public class ReplyCmd extends AbstractPlayerCommand {

    @Nonnull
    private final RequiredArg<String> messageArg =
            withRequiredArg("message", "server.commands.sirenscommands.reply.message.desc", GREEDY_STRING);

    public ReplyCmd(){
        super("reply", "server.commands.sirenscommands.reply.desc");

        addAliases("r");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.reply"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADVENTURER);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        UUID uuid = playerRef.getUuid();
        if(uuid == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.msg.failed"));
            return;
        }

        UUID targetUuid = MessageManager.getReplyTarget(uuid);
        if(targetUuid == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.reply.nobody"));
            return;
        }

        PlayerRef target = Universe.get().getPlayer(targetUuid);
        if(target == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.reply.offline"));
            return;
        }

        Whisper.deliver(context, playerRef, target, messageArg.get(context));
    }
}
