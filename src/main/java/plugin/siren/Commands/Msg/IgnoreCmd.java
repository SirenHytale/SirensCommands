package plugin.siren.Commands.Msg;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.permissions.PermissionsModule;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.ECS.Components.SirenPlayerComponent;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.Data.PlayerRecord;
import plugin.siren.Utils.MessageManager;
import plugin.siren.Utils.PlayerIndex;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.Set;
import java.util.UUID;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.STRING;

/**
 * Stops hearing from one player, in public chat and in private messages both.
 *
 * <p>{@code /msgtoggle} is all-or-nothing and does nothing about public chat,
 * which is the wrong shape when exactly one person is the problem.</p>
 *
 * <p>Takes a name rather than a {@code PLAYER_REF} so somebody can be ignored
 * while they are offline - which is when a player is most likely to be
 * tidying up after an argument.</p>
 */
public class IgnoreCmd extends AbstractPlayerCommand {

    /** Bounded so the per-message filter stays a cheap set lookup. */
    private static final int MAX_IGNORED = 100;

    @Nonnull
    private final RequiredArg<String> playerArg =
            withRequiredArg("player", "server.commands.sirenscommands.ignore.player.desc", STRING);

    public IgnoreCmd(){
        super("ignore", "server.commands.sirenscommands.ignore.desc");

        addAliases("block");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.ignore"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADVENTURER);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        UUID uuid = playerRef.getUuid();
        if(uuid == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.ignore.failed"));
            return;
        }

        AfkManager.markActive(uuid);

        String name = playerArg.get(context);
        PlayerRecord record = PlayerIndex.getByName(name);
        if(record == null || record.getUuid() == null){
            context.sendMessage(Message.translation("server.commands.sirenscommands.lookup.neverSeen")
                    .param("username", name)
                    .color(Text.ERROR));
            return;
        }

        UUID targetUuid;
        try {
            targetUuid = UUID.fromString(record.getUuid());
        } catch(IllegalArgumentException e){
            context.sendMessage(Text.error("server.commands.sirenscommands.ignore.failed"));
            return;
        }

        if(targetUuid.equals(uuid)){
            context.sendMessage(Text.error("server.commands.sirenscommands.ignore.self"));
            return;
        }

        // Staff cannot be ignored: a player who could mute the only people able
        // to warn them would be ignoring the wrong thing. Checked through the
        // permissions module by UUID rather than a PlayerRef, so the guard
        // holds for an offline target too - this command deliberately accepts
        // offline names, and an exemption that lapsed whenever the staff
        // member logged out would be defeated by waiting.
        if(PermissionsModule.get().hasPermission(targetUuid, "sirenscommands.ignore.exempt")){
            context.sendMessage(Message.translation("server.commands.sirenscommands.ignore.exempt")
                    .param("username", String.valueOf(record.getUsername()))
                    .color(Text.ERROR));
            return;
        }

        SirenPlayerComponent siren = store.ensureAndGetComponent(ref, SirenPlayerComponent.getComponentType());
        if(siren == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.ignore.failed"));
            return;
        }

        Set<UUID> ignored = siren.getIgnored();

        if(ignored.contains(targetUuid)){
            context.sendMessage(Message.translation("server.commands.sirenscommands.ignore.already")
                    .param("username", String.valueOf(record.getUsername()))
                    .color(Text.MUTED));
            return;
        }

        if(ignored.size() >= MAX_IGNORED){
            context.sendMessage(Message.translation("server.commands.sirenscommands.ignore.limit")
                    .param("limit", MAX_IGNORED)
                    .color(Text.ERROR));
            return;
        }

        ignored.add(targetUuid);
        siren.setIgnored(ignored);
        MessageManager.setIgnored(uuid, ignored);

        context.sendMessage(Message.translation("server.commands.sirenscommands.ignore.added")
                .param("username", String.valueOf(record.getUsername()))
                .color(Text.SUCCESS));
    }
}
