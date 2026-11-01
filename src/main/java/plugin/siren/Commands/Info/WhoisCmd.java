package plugin.siren.Commands.Info;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractTargetPlayerCommand;
import com.hypixel.hytale.protocol.packets.connection.PongType;
import com.hypixel.hytale.server.core.io.PacketHandler;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.Data.PlayerRecord;
import plugin.siren.Utils.PlayerIndex;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.UUID;

/**
 * One card describing a player: identity, where they are, how well connected
 * they are, and how long they have been coming here.
 *
 * <p>Pulls together what would otherwise be six separate lookups - vanilla can
 * tell you a player's position, ping and permission group, but only one at a
 * time and never alongside anything this mod tracks.</p>
 *
 * <p>Extends {@link AbstractTargetPlayerCommand}, so it runs on the target's
 * world thread and gets the {@code .other} permission split for free: looking
 * yourself up is ordinary, looking somebody else up is a staff action.</p>
 */
public class WhoisCmd extends AbstractTargetPlayerCommand {

    public WhoisCmd(){
        super("whois", "server.commands.sirenscommands.whois.desc");

        addAliases("playerinfo");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.whois"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADVENTURER);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nullable Ref<EntityStore> sourceRef,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef,
                           @Nonnull World world, @Nonnull Store<EntityStore> store){
        UUID uuid = playerRef.getUuid();

        context.sendMessage(Message.translation("server.commands.sirenscommands.whois.header")
                .param("username", playerRef.getUsername())
                .color(Text.CYAN)
                .bold(true));

        context.sendMessage(row("uuid", uuid == null ? "?" : uuid.toString()));
        context.sendMessage(row("world", world.getName()));

        TransformComponent transform = store.getComponent(ref, TransformComponent.getComponentType());
        if(transform != null){
            var position = transform.getPosition();
            context.sendMessage(row("position", Text.position(position.x(), position.y(), position.z())));
        }

        context.sendMessage(row("group", describeGroup(playerRef)));
        context.sendMessage(row("ping", describePing(playerRef)));

        if(uuid != null){
            PlayerRecord record = PlayerIndex.get(uuid);
            if(record != null){
                context.sendMessage(row("playtime", Text.duration(PlayerIndex.getLivePlaytimeMillis(uuid))));
                context.sendMessage(row("firstjoin", Text.ago(record.getFirstJoin())));
            }

            AfkManager.AfkState away = AfkManager.getState(uuid);
            if(away != null){
                String detail = Text.duration(System.currentTimeMillis() - away.getSinceMillis());
                if(away.getReason() != null){
                    detail = detail + " (" + away.getReason() + ")";
                }
                context.sendMessage(row("afk", detail));
            }
        }
    }

    /**
     * Builds one aligned {@code label: value} line.
     */
    @Nonnull
    private static Message row(@Nonnull String key, @Nonnull String value){
        return Message.translation("server.commands.sirenscommands.whois." + key)
                .param("value", value)
                .color(Text.ACCENT);
    }

    /**
     * The highest permission group the player holds.
     *
     * <p>Walked from the top down and reported as the first match, because a
     * player in the Admin group is also in every group beneath it and listing
     * all of them would say nothing.</p>
     */
    @Nonnull
    private static String describeGroup(@Nonnull PlayerRef playerRef){
        String[] groups = {
                HytalePermissionsProvider.GROUP_ADMIN,
                HytalePermissionsProvider.GROUP_SERVER_EDITOR,
                HytalePermissionsProvider.GROUP_WORLD_EDITOR,
                HytalePermissionsProvider.GROUP_BUILDER,
                HytalePermissionsProvider.GROUP_ADVENTURER
        };

        for(String group : groups){
            if(playerRef.hasPermission(group)){
                return group;
            }
        }
        return HytalePermissionsProvider.GROUP_NONE;
    }

    /**
     * The player's round-trip latency, averaged over the last second.
     *
     * <p>{@code Tick} rather than {@code Raw}: it is the one that includes the
     * server's own tick scheduling, which is what a player actually feels.</p>
     */
    @Nonnull
    private static String describePing(@Nonnull PlayerRef playerRef){
        var metric = playerRef.getPacketHandler()
                .getPingInfo(PongType.Tick)
                .getPingMetricSet();

        double average = metric.getAverage(PacketHandler.PingInfo.ONE_SECOND_INDEX);
        long millis = PacketHandler.PingInfo.TIME_UNIT.toMillis(Math.round(average));
        return millis + "ms";
    }
}
