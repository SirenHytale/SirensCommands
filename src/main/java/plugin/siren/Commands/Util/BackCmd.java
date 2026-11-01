package plugin.siren.Commands.Util;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import plugin.siren.ECS.Components.SirenPlayerComponent;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.TeleportUtil;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;

/**
 * Returns you to where you last died.
 *
 * <p>Replaces the mod's old {@code back} macro, which was a shortcut over
 * vanilla {@code /tp back}. That walks a general teleport history and a death
 * never enters it, so the one place a player most wants to get back to was the
 * one place the old command could not take them.</p>
 *
 * <p>Recorded by {@link plugin.siren.ECS.Systems.SirenDeathSystem} and cleared
 * on use, so a second {@code /back} does not send the player to a grave they
 * have already emptied. Vanilla {@code /tp back} still works and still walks the
 * teleport history - including the jump this command makes, so an accidental
 * {@code /back} is itself undoable.</p>
 */
public class BackCmd extends AbstractPlayerCommand {

    public BackCmd(){
        super("back", "server.commands.sirenscommands.back.desc");

        addAliases("deathback");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.back"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_BUILDER);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        if(playerRef.getUuid() != null){
            AfkManager.markActive(playerRef.getUuid());
        }

        SirenPlayerComponent siren = store.ensureAndGetComponent(ref, SirenPlayerComponent.getComponentType());
        if(siren == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.back.failed"));
            return;
        }

        String deathWorldName = siren.getDeathWorld();
        if(deathWorldName == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.back.noDeath"));
            return;
        }

        World deathWorld = deathWorldName.equals(world.getName())
                ? world
                : Universe.get().getWorld(deathWorldName);

        if(deathWorld == null){
            context.sendMessage(Message.translation("server.commands.sirenscommands.back.worldGone")
                    .param("world", deathWorldName)
                    .color(Text.ERROR));
            // The world is gone for good, so the record is dead weight.
            siren.clearDeathLocation();
            return;
        }

        Vector3d destination = new Vector3d(siren.getDeathX(), siren.getDeathY(), siren.getDeathZ());

        // Cleared BEFORE the teleport, not after: the teleport is attached as a
        // component and resolves later, and leaving the record in place until
        // then would let a second /back fire off a duplicate trip.
        siren.clearDeathLocation();

        TeleportUtil.teleportToPosition(ref, world, deathWorld, destination, Rotation3f.NaN, "Siren death");

        context.sendMessage(Message.translation("server.commands.sirenscommands.back.returned")
                .param("position", Text.position(destination.x, destination.y, destination.z))
                .color(Text.SUCCESS));
    }
}
