package plugin.siren.Commands.Util;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.server.core.Message;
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
 * Teleports you to the block you are looking at.
 *
 * <p>A builder's command: far quicker than walking, and the reason every
 * server plugin suite has one. Lands on the last empty spot before the
 * surface, so you stand on what you were looking at rather than inside it.</p>
 */
public class JumpCmd extends AbstractPlayerCommand {

    /** How far the ray looks, in blocks. */
    static final double RANGE = 128.0;
    /** Roughly eye height above the entity's feet. */
    static final double EYE_HEIGHT = 1.6;

    public JumpCmd(){
        super("jump", "server.commands.sirenscommands.jump.desc");

        addAliases("j");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.jump"));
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
            context.sendMessage(Text.error("server.commands.sirenscommands.jump.failed"));
            return;
        }

        Vector3d direction = head.getDirection();
        if(direction == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.jump.failed"));
            return;
        }

        var position = transform.getPosition();
        Vector3d eyes = new Vector3d(position.x(), position.y() + EYE_HEIGHT, position.z());

        Raycast.Hit hit = Raycast.toSurface(world, eyes, direction, RANGE);
        if(hit == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.jump.noTarget"));
            return;
        }

        TeleportUtil.teleportToPosition(ref, world, null, hit.position(), Rotation3f.NaN, "Siren jump");

        context.sendMessage(Message.translation("server.commands.sirenscommands.jump.jumped")
                .param("position", Text.position(hit.position().x, hit.position().y, hit.position().z))
                .color(Text.SUCCESS));
    }
}
