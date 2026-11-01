package plugin.siren.Commands.Util;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.modules.entity.teleport.Teleport;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.TeleportUtil;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.UUID;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.WORLD;

/**
 * Sends you to another world's spawn point.
 *
 * <p>The top-level spelling of vanilla's {@code /tp world <name>}. Uses the
 * destination world's own spawn provider, so a world with a per-player spawn
 * rule is honored rather than being overridden with a fixed point.</p>
 */
public class TpWorldCmd extends AbstractPlayerCommand {

    @Nonnull
    private final RequiredArg<World> worldArg =
            withRequiredArg("world", "server.commands.sirenscommands.tpworld.world.desc", WORLD);

    public TpWorldCmd(){
        super("tpworld", "server.commands.sirenscommands.tpworld.desc");

        addAliases("worldtp", "goworld");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.tpworld"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_WORLD_EDITOR);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        if(playerRef.getUuid() != null){
            AfkManager.markActive(playerRef.getUuid());
        }

        World destination = worldArg.get(context);

        if(destination.getName().equals(world.getName())){
            context.sendMessage(Text.error("server.commands.sirenscommands.tpworld.already"));
            return;
        }

        // The (world, uuid) overload, NOT the (ref, store) one: that default
        // resolves the world from the store, and this store is the world the
        // player is LEAVING - a height-fitted spawn rule would read the wrong
        // world's terrain.
        UUID uuid = playerRef.getUuid();
        if(uuid == null){
            sendNoSpawn(context, destination);
            return;
        }
        var spawnProvider = destination.getWorldConfig().getSpawnProvider();
        if(spawnProvider == null){
            sendNoSpawn(context, destination);
            return;
        }

        // Engine 0.7.0 resolves spawn points asynchronously (a height-fitted
        // spawn may have to load terrain first). The teleport is applied once it
        // answers, back on the player's own world thread, through the store -
        // the command's own accessor is long gone by then.
        spawnProvider.getSpawnPointAsync(destination, uuid).whenCompleteAsync((spawnPoint, error) -> {
            if(!ref.isValid()){
                return;
            }
            if(error != null || spawnPoint == null){
                sendNoSpawn(context, destination);
                return;
            }

            TeleportUtil.recordHistory(ref, world, "World " + destination.getName());
            ref.getStore().addComponent(ref, Teleport.getComponentType(), Teleport.createForPlayer(destination, spawnPoint));

            context.sendMessage(Message.translation("server.commands.sirenscommands.tpworld.travelled")
                    .param("world", destination.getName())
                    .color(Text.SUCCESS));
        }, world);
    }

    private static void sendNoSpawn(@Nonnull CommandContext context, @Nonnull World destination){
        context.sendMessage(Message.translation("server.commands.sirenscommands.tpworld.noSpawn")
                .param("world", destination.getName())
                .color(Text.ERROR));
    }
}
