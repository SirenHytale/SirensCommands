package plugin.siren.Commands.Tpa;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.Utils.TpaManager;

import javax.annotation.Nonnull;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.PLAYER_REF;

/**
 * Asks another player to come to you.
 *
 * <p>The mirror of {@code /tpa}: the same consent flow, travelling the other
 * way. Which way it goes is recorded on the request, so {@code /tpaccept} does
 * not have to know which command produced it.</p>
 */
public class TpaHereCmd extends AbstractPlayerCommand {

    @Nonnull
    private final RequiredArg<PlayerRef> targetArg =
            withRequiredArg("player", "server.commands.sirenscommands.tpahere.player.desc", PLAYER_REF);

    public TpaHereCmd(){
        super("tpahere", "server.commands.sirenscommands.tpahere.desc");

        addAliases("tpaskhere");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.tpahere"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADVENTURER);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        TpaCmd.submit(context, playerRef, targetArg.get(context), TpaManager.Direction.TO_REQUESTER);
    }
}
