package plugin.siren.Commands.Util;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.INTEGER;

/**
 * Lists the players near you, closest first, with how far away each one is.
 *
 * <p>Only players in your own world are considered. Distance between worlds is
 * not a number that means anything, and including them would put an
 * unreachable player at the top of the list.</p>
 */
public class NearCmd extends AbstractPlayerCommand {

    /** The radius used when the player does not give one. */
    private static final int DEFAULT_RADIUS = 200;
    /** Beyond this, the answer is {@code /list} rather than {@code /near}. */
    private static final int MAX_RADIUS = 5000;

    public NearCmd(){
        super("near", "server.commands.sirenscommands.near.desc");

        addAliases("nearby");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.near"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADVENTURER);

        addUsageVariant(new NearRadiusCmd());
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        scan(context, store, ref, playerRef, world, DEFAULT_RADIUS);
    }

    /**
     * {@code /near <radius>}.
     */
    private static class NearRadiusCmd extends AbstractPlayerCommand {

        @Nonnull
        private final RequiredArg<Integer> radiusArg =
                withRequiredArg("radius", "server.commands.sirenscommands.near.radius.desc", INTEGER);

        NearRadiusCmd(){
            super("server.commands.sirenscommands.near.desc");
        }

        @Override
        protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                               @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
            scan(context, store, ref, playerRef, world, radiusArg.get(context));
        }
    }

    private static void scan(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                             @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef,
                             @Nonnull World world, int requestedRadius){
        UUID uuid = playerRef.getUuid();
        if(uuid != null){
            AfkManager.markActive(uuid);
        }

        int radius = Math.max(1, Math.min(MAX_RADIUS, requestedRadius));

        TransformComponent selfTransform = store.getComponent(ref, TransformComponent.getComponentType());
        if(selfTransform == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.near.failed"));
            return;
        }

        var self = selfTransform.getPosition();
        double limitSquared = (double) radius * radius;

        List<Entry> found = new ArrayList<>();

        // getPlayerRefs is this world's own list, and we are already on this
        // world's thread, so every transform below is safe to read directly.
        for(PlayerRef other : world.getPlayerRefs()){
            UUID otherUuid = other.getUuid();
            if(otherUuid == null || otherUuid.equals(uuid)){
                continue;
            }

            Ref<EntityStore> otherRef = other.getReference();
            if(otherRef == null || !otherRef.isValid()){
                continue;
            }

            TransformComponent transform = store.getComponent(otherRef, TransformComponent.getComponentType());
            if(transform == null){
                continue;
            }

            var position = transform.getPosition();
            double dx = position.x() - self.x();
            double dy = position.y() - self.y();
            double dz = position.z() - self.z();
            double distanceSquared = (dx * dx) + (dy * dy) + (dz * dz);

            if(distanceSquared <= limitSquared){
                found.add(new Entry(other.getUsername(), Math.sqrt(distanceSquared), AfkManager.isAfk(otherUuid)));
            }
        }

        if(found.isEmpty()){
            context.sendMessage(Message.translation("server.commands.sirenscommands.near.nobody")
                    .param("radius", radius)
                    .color(Text.MUTED));
            return;
        }

        found.sort(Comparator.comparingDouble(entry -> entry.distance));

        context.sendMessage(Message.translation("server.commands.sirenscommands.near.header")
                .param("count", found.size())
                .param("radius", radius)
                .color(Text.CYAN)
                .bold(true));

        for(Entry entry : found){
            context.sendMessage(Message.translation(entry.afk
                            ? "server.commands.sirenscommands.near.entryAfk"
                            : "server.commands.sirenscommands.near.entry")
                    .param("username", entry.username)
                    .param("distance", (long) Math.round(entry.distance))
                    .color(entry.afk ? Text.MUTED : Text.ACCENT));
        }
    }

    /**
     * One nearby player, held only long enough to sort the list by distance.
     */
    private record Entry(String username, double distance, boolean afk) {
    }
}
