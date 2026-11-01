package plugin.siren.Commands.Info;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.Universe;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.Data.PlayerRecord;
import plugin.siren.Utils.PlayerIndex;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.UUID;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.STRING;

/**
 * When a player was last online.
 *
 * <p>Reports three distinct states rather than one: online now, online but
 * away, or last seen at some point in the past. Collapsing the first two would
 * lose the answer to the question people actually ask when they type this -
 * "are they there?"</p>
 */
public class SeenCmd extends CommandBase {

    @Nonnull
    private final RequiredArg<String> playerArg =
            withRequiredArg("player", "server.commands.sirenscommands.seen.player.desc", STRING);

    public SeenCmd(){
        super("seen", "server.commands.sirenscommands.seen.desc");

        addAliases("lastseen");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.seen"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADVENTURER);
    }

    @Override
    protected void executeSync(@Nonnull CommandContext context){
        String name = playerArg.get(context);

        PlayerRecord record = PlayerIndex.getByName(name);
        if(record == null || record.getUuid() == null){
            context.sendMessage(Message.translation("server.commands.sirenscommands.lookup.neverSeen")
                    .param("username", name)
                    .color(Text.ERROR));
            return;
        }

        UUID uuid;
        try {
            uuid = UUID.fromString(record.getUuid());
        } catch(IllegalArgumentException e){
            context.sendMessage(Text.error("server.commands.sirenscommands.lookup.failed"));
            return;
        }

        String username = String.valueOf(record.getUsername());
        boolean online = Universe.get().getPlayer(uuid) != null;

        if(!online){
            context.sendMessage(Message.translation("server.commands.sirenscommands.seen.offline")
                    .param("username", username)
                    .param("ago", Text.ago(record.getLastSeen()))
                    .color(Text.CYAN));
            return;
        }

        AfkManager.AfkState away = AfkManager.getState(uuid);
        if(away == null){
            context.sendMessage(Message.translation("server.commands.sirenscommands.seen.online")
                    .param("username", username)
                    .color(Text.SUCCESS));
            return;
        }

        Message message = away.getReason() != null
                ? Message.translation("server.commands.sirenscommands.seen.awayReason")
                        .param("username", username)
                        .param("duration", Text.duration(System.currentTimeMillis() - away.getSinceMillis()))
                        .param("reason", away.getReason())
                : Message.translation("server.commands.sirenscommands.seen.away")
                        .param("username", username)
                        .param("duration", Text.duration(System.currentTimeMillis() - away.getSinceMillis()));

        context.sendMessage(message.color(Text.MUTED));
    }
}
