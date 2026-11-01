package plugin.siren.Commands;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Who is connected to the server.
 *
 * <p>Vanilla {@code /who} lists players world by world. This is the one-line
 * summary with a count, and it marks who is away - the two questions people
 * actually ask are "how busy is it?" and "is anyone around?", and a plain list
 * answers neither.</p>
 */
public class PlayersCmd extends CommandBase {

    public PlayersCmd(){
        super("players", "server.commands.sirenscommands.players");

        addAliases("list", "online");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.players"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_NONE);
    }

    @Override
    protected void executeSync(@Nonnull CommandContext context){
        List<PlayerRef> players = new ArrayList<>(Universe.get().getPlayers());
        players.sort(Comparator.comparing(PlayerRef::getUsername, String.CASE_INSENSITIVE_ORDER));

        int away = 0;
        for(PlayerRef playerRef : players){
            UUID uuid = playerRef.getUuid();
            if(uuid != null && AfkManager.isAfk(uuid)){
                away++;
            }
        }

        context.sendMessage(Message.translation(away > 0
                        ? "server.commands.sirenscommands.players.countAway"
                        : "server.commands.sirenscommands.players.count")
                .param("count", players.size())
                .param("away", away)
                .color(Text.CYAN)
                .bold(true));

        if(players.isEmpty()){
            return;
        }

        // Composed from children rather than joined into one string, so an away
        // player can be greyed out individually.
        Message line = Message.empty();
        for(int i = 0; i < players.size(); i++){
            if(i != 0){
                line.insert(Message.raw(", ").color(Text.MUTED));
            }

            PlayerRef playerRef = players.get(i);
            UUID uuid = playerRef.getUuid();
            boolean isAway = uuid != null && AfkManager.isAfk(uuid);

            line.insert(Message.raw(playerRef.getUsername()).color(isAway ? Text.MUTED : Text.ACCENT));
            if(isAway){
                line.insert(Message.raw(" [afk]").color(Text.MUTED).italic(true));
            }
        }

        context.sendMessage(line);
    }
}
