package plugin.siren.Commands.Afk;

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
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.UUID;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.GREEDY_STRING;

/**
 * Marks you as away, with an optional reason.
 *
 * <p>The engine has no idle concept outside the instance-removal system, so
 * everything about being away is this mod's - see
 * {@link plugin.siren.ECS.Systems.SirenActivitySystem} for how the automatic
 * side of it works.</p>
 *
 * <p>Bare {@code /afk} while already away clears it, so the same command both
 * leaves and returns. {@code /afk <reason>} is a usage variant with a real
 * positional argument; giving a reason while away replaces the reason instead
 * of returning, which is what somebody correcting themselves meant.</p>
 */
public class AfkCmd extends AbstractPlayerCommand {

    /** Long enough to explain, short enough not to be a soapbox. */
    private static final int MAX_REASON_LENGTH = 48;

    public AfkCmd(){
        super("afk", "server.commands.sirenscommands.afk.desc");

        addAliases("away");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.afk"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADVENTURER);

        addUsageVariant(new AfkReasonCmd());
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        toggle(context, playerRef, null);
    }

    /**
     * {@code /afk <reason>}.
     */
    private static class AfkReasonCmd extends AbstractPlayerCommand {

        @Nonnull
        private final RequiredArg<String> reasonArg =
                withRequiredArg("reason", "server.commands.sirenscommands.afk.reason.desc", GREEDY_STRING);

        AfkReasonCmd(){
            super("server.commands.sirenscommands.afk.desc");
        }

        @Override
        protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                               @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
            toggle(context, playerRef, reasonArg.get(context));
        }
    }

    /**
     * The whole command, shared by both shapes.
     *
     * @param reason The trimmed reason, or {@code null} when none was given.
     */
    private static void toggle(@Nonnull CommandContext context, @Nonnull PlayerRef playerRef,
                               @Nullable String reason){
        UUID uuid = playerRef.getUuid();
        if(uuid == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.afk.failed"));
            return;
        }

        if(reason != null){
            reason = reason.strip();
            if(reason.length() > MAX_REASON_LENGTH){
                reason = reason.substring(0, MAX_REASON_LENGTH);
            }
            if(reason.isEmpty()){
                reason = null;
            }
        }

        boolean wasAfk = AfkManager.isAfk(uuid);

        // A reason given while already away is a correction, not a return.
        if(wasAfk && reason == null){
            AfkManager.clearAfk(uuid);
            AfkManager.markActive(uuid);
            context.sendMessage(Text.success("server.commands.sirenscommands.afk.back"));
            announce(playerRef, Message.translation("server.commands.sirenscommands.afk.returned")
                    .param("username", playerRef.getUsername())
                    .color(Text.MUTED));
            return;
        }

        AfkManager.setAfk(uuid, reason, false);

        context.sendMessage(reason == null
                ? Text.line("server.commands.sirenscommands.afk.now")
                : Message.translation("server.commands.sirenscommands.afk.nowReason")
                        .param("reason", reason)
                        .color(Text.CYAN));

        // A corrected reason is not news - everyone was already told they left.
        if(wasAfk){
            return;
        }

        announce(playerRef, reason == null
                ? Message.translation("server.commands.sirenscommands.afk.nowAway")
                        .param("username", playerRef.getUsername())
                        .color(Text.MUTED)
                : Message.translation("server.commands.sirenscommands.afk.nowAwayReason")
                        .param("username", playerRef.getUsername())
                        .param("reason", reason)
                        .color(Text.MUTED));
    }

    /**
     * Tells everyone else online, if the owner left AFK announcements on. The
     * player themselves already got a personal line - sending them the
     * broadcast too would say the same thing twice.
     */
    private static void announce(@Nonnull PlayerRef self, @Nonnull Message message){
        if(!SirensCommands.getConfig().isAfkBroadcast()){
            return;
        }
        UUID selfUuid = self.getUuid();
        for(PlayerRef online : Universe.get().getPlayers()){
            if(selfUuid != null && selfUuid.equals(online.getUuid())){
                continue;
            }
            online.sendMessage(message);
        }
    }
}
