package plugin.siren.Commands.Admin;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import plugin.siren.SirensCommands;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.GREEDY_STRING;

/**
 * Announces something to the whole server, with a configurable prefix.
 *
 * <p>Vanilla {@code /say} prefixes the sender's name, which is the wrong shape
 * for a server announcement - players should see that the server is speaking,
 * not that a particular admin is.</p>
 */
public class BroadcastCmd extends CommandBase {

    @Nonnull
    private final RequiredArg<String> messageArg =
            withRequiredArg("message", "server.commands.sirenscommands.broadcast.message.desc", GREEDY_STRING);

    public BroadcastCmd(){
        super("broadcast", "server.commands.sirenscommands.broadcast.desc");

        addAliases("bc", "announce");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.broadcast"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_SERVER_EDITOR);
    }

    @Override
    protected void executeSync(@Nonnull CommandContext context){
        String body = messageArg.get(context).strip();
        if(body.isEmpty()){
            context.sendMessage(Text.error("server.commands.sirenscommands.broadcast.empty"));
            return;
        }

        String prefix = SirensCommands.getConfig().getBroadcastPrefix();

        // Composed as children rather than as one string with params, because
        // the prefix and the body carry different colors and a single message
        // can only hold one.
        Message line = Message.empty();
        if(!prefix.isEmpty()){
            line.insert(Message.raw(prefix + " ").color(Text.CYAN).bold(true));
        }
        line.insert(Message.raw(body).color(Text.ACCENT));

        for(PlayerRef playerRef : Universe.get().getPlayers()){
            playerRef.sendMessage(line);
        }

        // The console gets its own copy: it is not in getPlayers(), and an
        // owner typing this at the console would otherwise see nothing happen.
        if(!context.isPlayer()){
            context.sendMessage(line);
        }
    }
}
