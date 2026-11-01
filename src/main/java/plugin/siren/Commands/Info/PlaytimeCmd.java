package plugin.siren.Commands.Info;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import plugin.siren.Utils.Data.PlayerRecord;
import plugin.siren.Utils.PlayerIndex;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.UUID;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.STRING;

/**
 * How long a player has played on this server.
 *
 * <p>The engine tracks nothing of the sort, so this reads from the mod's own
 * index. Takes a plain name rather than a {@code PLAYER_REF} on purpose: the
 * whole point is that it also answers for players who are not online.</p>
 *
 * <p>Bare {@code /playtime} answers for yourself; {@code /playtime <player>}
 * is a usage variant with a real positional argument.</p>
 */
public class PlaytimeCmd extends CommandBase {

    public PlaytimeCmd(){
        super("playtime", "server.commands.sirenscommands.playtime.desc");

        addAliases("played");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.playtime"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADVENTURER);

        addUsageVariant(new PlaytimeOtherCmd());
    }

    @Override
    protected void executeSync(@Nonnull CommandContext context){
        report(context, null);
    }

    /**
     * {@code /playtime <player>}.
     */
    private static class PlaytimeOtherCmd extends CommandBase {

        @Nonnull
        private final RequiredArg<String> playerArg =
                withRequiredArg("player", "server.commands.sirenscommands.playtime.player.desc", STRING);

        PlaytimeOtherCmd(){
            super("server.commands.sirenscommands.playtime.desc");
        }

        @Override
        protected void executeSync(@Nonnull CommandContext context){
            report(context, playerArg.get(context));
        }
    }

    private static void report(@Nonnull CommandContext context, @Nullable String name){
        PlayerRecord record = Lookup.resolve(context, name);
        if(record == null){
            return;
        }

        // The live total, so a player who checks their own playtime does not
        // see a number that lags by up to one flush interval. Falls back to
        // the persisted total when the stored UUID does not parse - a
        // hand-edited index row should degrade, not throw out of the command.
        long millis = record.getPlaytimeMillis();
        if(record.getUuid() != null){
            try {
                millis = PlayerIndex.getLivePlaytimeMillis(UUID.fromString(record.getUuid()));
            } catch(IllegalArgumentException e){
                // Keep the persisted total.
            }
        }

        context.sendMessage(Message.translation("server.commands.sirenscommands.playtime.result")
                .param("username", String.valueOf(record.getUsername()))
                .param("duration", Text.duration(millis))
                .color(Text.CYAN));
    }
}
