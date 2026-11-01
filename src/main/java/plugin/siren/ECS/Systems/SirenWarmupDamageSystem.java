package plugin.siren.ECS.Systems;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.SystemGroup;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageEventSystem;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageModule;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.SirensCommands;
import plugin.siren.Utils.Text;
import plugin.siren.Utils.WarmupManager;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Cancels a pending teleport warmup when the player waiting on it takes a hit.
 *
 * <p>This is the whole point of the warmup. Without it, {@code /tpa} is an
 * escape hatch out of any fight that is going badly; with it, a player who is
 * being hit stays where they are.</p>
 *
 * <p>Registered only as an observer - it reads the damage and cancels a
 * warmup, and never modifies the damage itself.</p>
 */
public class SirenWarmupDamageSystem extends DamageEventSystem {

    private static final Query<EntityStore> QUERY = Query.and(
            Player.getComponentType(),
            PlayerRef.getComponentType());

    @Nullable
    @Override
    public SystemGroup<EntityStore> getGroup(){
        return DamageModule.get().getFilterDamageGroup();
    }

    @Nonnull
    @Override
    public Query<EntityStore> getQuery(){
        return QUERY;
    }

    @Override
    public void handle(int index, @Nonnull ArchetypeChunk<EntityStore> archetypeChunk, @Nonnull Store<EntityStore> store,
                       @Nonnull CommandBuffer<EntityStore> commandBuffer, @Nonnull Damage damage){
        if(!SirensCommands.getConfig().isTpaCancelOnDamage()){
            return;
        }

        PlayerRef playerRef = archetypeChunk.getComponent(index, PlayerRef.getComponentType());
        if(playerRef == null){
            return;
        }

        UUID uuid = playerRef.getUuid();
        if(uuid == null || WarmupManager.peek(uuid) == null){
            return;
        }

        WarmupManager.cancel(uuid);
        playerRef.sendMessage(Text.error("server.commands.sirenscommands.tpa.warmupDamaged"));
    }
}
