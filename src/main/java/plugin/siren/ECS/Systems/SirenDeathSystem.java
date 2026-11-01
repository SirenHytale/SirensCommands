package plugin.siren.ECS.Systems;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathComponent;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathSystems;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.ECS.Components.SirenPlayerComponent;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;

/**
 * Remembers where a player died, so {@code /back} can return them to their
 * body.
 *
 * <p>Distinct from vanilla {@code /tp back}, which walks a general teleport
 * history: dying is not a teleport, so it never enters that history, and the
 * one place a player most wants to return to is the one place vanilla cannot
 * take them.</p>
 *
 * <p>Writes through the {@link CommandBuffer} rather than the {@link Store} -
 * a system must never put a component straight onto the store mid-tick.</p>
 */
public class SirenDeathSystem extends DeathSystems.OnDeathSystem {

    private static final Query<EntityStore> QUERY = Query.and(
            Player.getComponentType(),
            TransformComponent.getComponentType());

    @Nonnull
    @Override
    public Query<EntityStore> getQuery(){
        return QUERY;
    }

    @Override
    public void onComponentAdded(@Nonnull Ref<EntityStore> ref, @Nonnull DeathComponent component,
                                 @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer){
        PlayerRef playerRef = store.getComponent(ref, PlayerRef.getComponentType());
        if(playerRef == null){
            return;
        }

        TransformComponent transform = store.getComponent(ref, TransformComponent.getComponentType());
        if(transform == null){
            return;
        }

        SirenPlayerComponent siren = commandBuffer.ensureAndGetComponent(ref, SirenPlayerComponent.getComponentType());
        if(siren == null){
            return;
        }

        var position = transform.getPosition();
        var world = store.getExternalData().getWorld();
        siren.setDeathLocation(world.getName(), position.x(), position.y(), position.z());

        playerRef.sendMessage(Text.line("server.commands.sirenscommands.back.recorded"));
    }
}
