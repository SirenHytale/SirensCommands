package plugin.siren.Commands.Info;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import plugin.siren.Utils.Data.PlayerRecord;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.STRING;

/**
 * When a player first set foot on the server.
 *
 * <p>Reports both the absolute date and how long ago that was. The date is
 * what an owner wants when they are reconstructing a timeline; the elapsed time
 * is what a player wants when they are bragging.</p>
 *
 * <p>Bare {@code /firstjoin} answers for yourself; {@code /firstjoin <player>}
 * is a usage variant with a real positional argument.</p>
 */
public class FirstJoinCmd extends CommandBase {

    /**
     * Server-local, not UTC. This line is read by people sitting in the same
     * room as the server owner far more often than it is read by anybody
     * reconciling logs.
     */
    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    public FirstJoinCmd(){
        super("firstjoin", "server.commands.sirenscommands.firstjoin.desc");

        addAliases("firstseen");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.firstjoin"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADVENTURER);

        addUsageVariant(new FirstJoinOtherCmd());
    }

    @Override
    protected void executeSync(@Nonnull CommandContext context){
        report(context, null);
    }

    /**
     * {@code /firstjoin <player>}.
     */
    private static class FirstJoinOtherCmd extends CommandBase {

        @Nonnull
        private final RequiredArg<String> playerArg =
                withRequiredArg("player", "server.commands.sirenscommands.firstjoin.player.desc", STRING);

        FirstJoinOtherCmd(){
            super("server.commands.sirenscommands.firstjoin.desc");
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

        context.sendMessage(Message.translation("server.commands.sirenscommands.firstjoin.result")
                .param("username", String.valueOf(record.getUsername()))
                .param("date", FORMATTER.format(Instant.ofEpochMilli(record.getFirstJoin())))
                .param("ago", Text.ago(record.getFirstJoin()))
                .color(Text.CYAN));
    }
}
