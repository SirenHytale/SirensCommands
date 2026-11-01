package plugin.siren.Utils;

import com.hypixel.hytale.builtin.teleport.components.TeleportHistory;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.math.vector.Rotation3fc;
import com.hypixel.hytale.math.vector.Transform;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.teleport.Teleport;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Teleports that may cross a world boundary.
 *
 * <p>Two players can be on two different world threads, and a world's entity
 * store may only be touched from its own thread. Every method here follows the
 * same three-step shape the engine's own {@code /tp <player>} uses: read the
 * destination on the destination's thread, hop back to the mover's thread, and
 * only then attach the {@link Teleport} component.</p>
 *
 * <p>Each teleport also appends to the player's {@link TeleportHistory}, so
 * vanilla {@code /tp back} keeps working across anything this mod moves.</p>
 */
public final class TeleportUtil {

    private TeleportUtil(){
    }

    /**
     * Sends one player to where another player is standing right now.
     *
     * <p>The destination is read at the moment the teleport resolves, not when
     * it was requested - a warmup that read the position up front would land
     * the mover where the target used to be.</p>
     *
     * @param moverUuid  The player being moved.
     * @param targetUuid The player being moved to.
     * @param reason     A short label for the teleport history.
     * @param onResult   Called with {@code true} once the teleport is attached,
     *                   or {@code false} if either player could not be
     *                   resolved. Runs on a world thread.
     */
    public static void teleportToPlayer(@Nonnull UUID moverUuid, @Nonnull UUID targetUuid,
                                        @Nonnull String reason, @Nonnull Consumer<Boolean> onResult){
        PlayerRef moverPlayerRef = Universe.get().getPlayer(moverUuid);
        PlayerRef targetPlayerRef = Universe.get().getPlayer(targetUuid);
        if(moverPlayerRef == null || targetPlayerRef == null){
            onResult.accept(false);
            return;
        }

        Ref<EntityStore> moverRef = moverPlayerRef.getReference();
        Ref<EntityStore> targetRef = targetPlayerRef.getReference();
        if(moverRef == null || !moverRef.isValid() || targetRef == null || !targetRef.isValid()){
            onResult.accept(false);
            return;
        }

        var moverStore = moverRef.getStore();
        var targetStore = targetRef.getStore();
        World moverWorld = moverStore.getExternalData().getWorld();
        World targetWorld = targetStore.getExternalData().getWorld();

        targetWorld.execute(() -> {
            var targetTransform = targetStore.getComponent(targetRef, TransformComponent.getComponentType());
            var targetHead = targetStore.getComponent(targetRef, HeadRotation.getComponentType());
            if(targetTransform == null || targetHead == null){
                onResult.accept(false);
                return;
            }

            Transform destination = new Transform(
                    new Vector3d(targetTransform.getPosition()),
                    new Rotation3f(targetHead.getRotation()));

            moverWorld.execute(() -> {
                if(!moverRef.isValid()){
                    onResult.accept(false);
                    return;
                }

                recordHistory(moverRef, moverWorld, reason);
                moverStore.addComponent(moverRef, Teleport.getComponentType(),
                        Teleport.createForPlayer(targetWorld, destination));
                onResult.accept(true);
            });
        });
    }

    /**
     * Sends a player to a fixed position, optionally in another world.
     *
     * <p>Must be called on the mover's world thread - every caller of this
     * already is one, so hopping again would only add a frame of latency.</p>
     *
     * @param moverRef        The player being moved.
     * @param currentWorld    The world they are in now.
     * @param destinationWorld The world to land in, or {@code null} to stay put.
     * @param position        Where to land.
     * @param rotation        Which way to face, or {@link Rotation3f#NaN} to
     *                        keep the player's current look.
     * @param reason          A short label for the teleport history.
     */
    public static void teleportToPosition(@Nonnull Ref<EntityStore> moverRef,
                                          @Nonnull World currentWorld,
                                          @Nullable World destinationWorld,
                                          @Nonnull Vector3d position,
                                          @Nonnull Rotation3fc rotation,
                                          @Nonnull String reason){
        if(!moverRef.isValid()){
            return;
        }

        recordHistory(moverRef, currentWorld, reason);

        var store = moverRef.getStore();
        store.addComponent(moverRef, Teleport.getComponentType(),
                Teleport.createForPlayer(destinationWorld, position, rotation));
    }

    /**
     * Appends the player's current location to their teleport history, so
     * vanilla {@code /tp back} can undo whatever is about to happen.
     *
     * <p>Called on the mover's world thread, before the teleport is attached -
     * afterwards the position component may already have moved.</p>
     *
     * @param ref    The player.
     * @param world  The world they are leaving.
     * @param reason A short label shown in {@code /tp history}.
     */
    public static void recordHistory(@Nonnull Ref<EntityStore> ref, @Nonnull World world, @Nonnull String reason){
        var store = ref.getStore();

        var transform = store.getComponent(ref, TransformComponent.getComponentType());
        var head = store.getComponent(ref, HeadRotation.getComponentType());
        if(transform == null || head == null){
            return;
        }

        store.ensureAndGetComponent(ref, TeleportHistory.getComponentType()).append(
                world,
                new Vector3d(transform.getPosition()),
                new Rotation3f(head.getRotation()),
                reason);
    }
}
