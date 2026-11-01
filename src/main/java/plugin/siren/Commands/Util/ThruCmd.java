package plugin.siren.Commands.Util;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.Raycast;
import plugin.siren.Utils.TeleportUtil;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;

/**
 * Steps you through the wall you are facing, to the first standable spot on
 * the other side.
 *
 * <p>The companion to {@code /jump}: that one lands you ON what you are
 * looking at, this one lands you BEHIND it. Refuses when there is no opening,
 * rather than dropping you inside solid rock.</p>
 */
public class ThruCmd extends AbstractPlayerCommand {

    /** Shorter range than /jump: this is for passing a wall, not crossing a valley. */
    private static final double RANGE = 32.0;

    public ThruCmd(){
        super("thru", "server.commands.sirenscommands.thru.desc");

        addAliases("through", "passthrough");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.thru"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_BUILDER);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        if(playerRef.getUuid() != null){
            AfkManager.markActive(playerRef.getUuid());
        }

        TransformComponent transform = store.getComponent(ref, TransformComponent.getComponentType());
        HeadRotation head = store.getComponent(ref, HeadRotation.getComponentType());
        if(transform == null || head == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.thru.failed"));
            return;
        }

        Vector3d direction = head.getDirection();
        if(direction == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.thru.failed"));
            return;
        }

        var position = transform.getPosition();
        Vector3d eyes = new Vector3d(position.x(), position.y() + JumpCmd.EYE_HEIGHT, position.z());

        Raycast.Hit hit = Raycast.throughWall(world, eyes, direction, RANGE);
        if(hit == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.thru.noOpening"));
            return;
        }

        TeleportUtil.teleportToPosition(ref, world, null, hit.position(), Rotation3f.NaN, "Siren thru");

        context.sendMessage(Text.success("server.commands.sirenscommands.thru.passed"));
    }
}
