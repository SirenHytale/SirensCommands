package plugin.siren.Commands.Staff;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.SirensCommands;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.Cooldowns;
import plugin.siren.Utils.Data.PlayerRecord;
import plugin.siren.Utils.PlayerIndex;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.UUID;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.GREEDY_STRING;
import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.STRING;

/**
 * Reports a player to the online staff.
 *
 * <p>Takes a name rather than a {@code PLAYER_REF}: the person worth reporting
 * has often just logged off, and refusing the report because of that would
 * lose the only account of what happened.</p>
 *
 * <p>Whether the reported player is online is included in the report, since it
 * decides whether staff should hurry.</p>
 */
public class ReportCmd extends AbstractPlayerCommand {

    private static final String COOLDOWN_KEY = "report";
    private static final int COOLDOWN_SECONDS = 60;
    private static final int MAX_LENGTH = 200;

    @Nonnull
    private final RequiredArg<String> playerArg =
            withRequiredArg("player", "server.commands.sirenscommands.report.player.desc", STRING);

    @Nonnull
    private final RequiredArg<String> reasonArg =
            withRequiredArg("reason", "server.commands.sirenscommands.report.reason.desc", GREEDY_STRING);

    public ReportCmd(){
        super("report", "server.commands.sirenscommands.report.desc");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.report"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADVENTURER);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        UUID uuid = playerRef.getUuid();
        if(uuid == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.report.failed"));
            return;
        }

        AfkManager.markActive(uuid);

        long waiting = Cooldowns.remaining(COOLDOWN_KEY, uuid);
        if(waiting > 0){
            context.sendMessage(Message.translation("server.commands.sirenscommands.report.cooldown")
                    .param("duration", Text.duration(waiting))
                    .color(Text.ERROR));
            return;
        }

        String name = playerArg.get(context);
        PlayerRecord record = PlayerIndex.getByName(name);
        if(record == null || record.getUuid() == null){
            context.sendMessage(Message.translation("server.commands.sirenscommands.lookup.neverSeen")
                    .param("username", name)
                    .color(Text.ERROR));
            return;
        }

        String reported = String.valueOf(record.getUsername());

        if(reported.equalsIgnoreCase(playerRef.getUsername())){
            context.sendMessage(Text.error("server.commands.sirenscommands.report.self"));
            return;
        }

        String reason = reasonArg.get(context).strip();
        if(reason.isEmpty()){
            context.sendMessage(Text.error("server.commands.sirenscommands.report.empty"));
            return;
        }
        if(reason.length() > MAX_LENGTH){
            reason = reason.substring(0, MAX_LENGTH);
        }

        boolean online;
        try {
            online = Universe.get().getPlayer(UUID.fromString(record.getUuid())) != null;
        } catch(IllegalArgumentException e){
            online = false;
        }

        int reached = Staff.notify(Message.translation(online
                        ? "server.commands.sirenscommands.report.entryOnline"
                        : "server.commands.sirenscommands.report.entryOffline")
                .param("reporter", playerRef.getUsername())
                .param("username", reported)
                .param("reason", reason)
                .color(Text.ERROR));

        // Every report also goes to the server log. This is what makes the
        // "has been recorded" reply true when no staff are online - the log
        // is the record, and it is there whether or not anybody was around
        // to see the chat line.
        SirensCommands.LOGGER.atInfo().log("[report] " + playerRef.getUsername()
                + " reports " + reported + (online ? " (online): " : " (offline): ") + reason);

        Cooldowns.set(COOLDOWN_KEY, uuid, COOLDOWN_SECONDS);

        // Always thanked, even with nobody on. A player who is told their
        // report went nowhere is a player who stops reporting.
        context.sendMessage(Message.translation(reached == 0
                        ? "server.commands.sirenscommands.report.filedOffline"
                        : "server.commands.sirenscommands.report.filed")
                .param("username", reported)
                .color(Text.SUCCESS));
    }
}
