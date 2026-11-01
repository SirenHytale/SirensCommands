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
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.Cooldowns;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.UUID;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.GREEDY_STRING;

/**
 * Asks the online staff for help.
 *
 * <p>Rate limited, because the one thing a staff request channel must not
 * become is a second chat. The cooldown applies per player and is generous
 * enough that a genuine request is never blocked.</p>
 */
public class HelpOpCmd extends AbstractPlayerCommand {

    private static final String COOLDOWN_KEY = "helpop";
    private static final int COOLDOWN_SECONDS = 30;
    private static final int MAX_LENGTH = 200;

    @Nonnull
    private final RequiredArg<String> messageArg =
            withRequiredArg("message", "server.commands.sirenscommands.helpop.message.desc", GREEDY_STRING);

    public HelpOpCmd(){
        super("helpop", "server.commands.sirenscommands.helpop.desc");

        addAliases("ac", "askstaff");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.helpop"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADVENTURER);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        UUID uuid = playerRef.getUuid();
        if(uuid == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.helpop.failed"));
            return;
        }

        AfkManager.markActive(uuid);

        long waiting = Cooldowns.remaining(COOLDOWN_KEY, uuid);
        if(waiting > 0){
            context.sendMessage(Message.translation("server.commands.sirenscommands.helpop.cooldown")
                    .param("duration", Text.duration(waiting))
                    .color(Text.ERROR));
            return;
        }

        String body = messageArg.get(context).strip();
        if(body.isEmpty()){
            context.sendMessage(Text.error("server.commands.sirenscommands.helpop.empty"));
            return;
        }
        if(body.length() > MAX_LENGTH){
            body = body.substring(0, MAX_LENGTH);
        }

        int reached = Staff.notify(Message.translation("server.commands.sirenscommands.helpop.entry")
                .param("username", playerRef.getUsername())
                .param("world", world.getName())
                .param("message", body)
                .color(Text.WHISPER));

        Cooldowns.set(COOLDOWN_KEY, uuid, COOLDOWN_SECONDS);

        // Told honestly either way. A player who thinks staff heard them will
        // wait; one who knows nobody is on will use /mail or come back later.
        context.sendMessage(reached == 0
                ? Text.line("server.commands.sirenscommands.helpop.nobodyOn")
                : Message.translation("server.commands.sirenscommands.helpop.sent")
                        .param("count", reached)
                        .color(Text.SUCCESS));
    }
}
