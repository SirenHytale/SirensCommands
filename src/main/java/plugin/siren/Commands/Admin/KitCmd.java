package plugin.siren.Commands.Admin;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.SirensCommands;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.Config.Kit;
import plugin.siren.Utils.Cooldowns;
import plugin.siren.Utils.KitManager;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.STRING;

/**
 * Claims a configured kit, or lists the ones you can claim.
 *
 * <p>{@code /kit} and {@code /kit list} both list; {@code /kit <name>} claims.
 * The listing only shows kits the player actually has permission for, so it
 * never advertises something they cannot have.</p>
 */
public class KitCmd extends AbstractPlayerCommand {

    public KitCmd(){
        super("kit", "server.commands.sirenscommands.kit.desc");

        addAliases("kits");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.kit"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_BUILDER);

        addSubCommand(new KitListCmd());
        addUsageVariant(new KitClaimCmd());
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        list(context, playerRef);
    }

    /**
     * Lists the kits this player may claim, with any cooldown still running.
     */
    private static void list(@Nonnull CommandContext context, @Nonnull PlayerRef playerRef){
        UUID uuid = playerRef.getUuid();
        if(uuid != null){
            AfkManager.markActive(uuid);
        }

        // One pass: allowed() is a permission lookup, so the answer is
        // collected once rather than asked again per kit for the render.
        List<Kit> visible = new ArrayList<>();
        for(Kit kit : SirensCommands.getConfig().getKits()){
            if(kit.getName() != null && allowed(kit, playerRef)){
                visible.add(kit);
            }
        }

        if(visible.isEmpty()){
            context.sendMessage(Text.line("server.commands.sirenscommands.kit.none"));
            return;
        }

        context.sendMessage(Message.translation("server.commands.sirenscommands.kit.listHeader")
                .param("count", visible.size())
                .color(Text.CYAN)
                .bold(true));

        for(Kit kit : visible){
            long waiting = uuid == null ? 0L : Cooldowns.remaining(KitManager.cooldownKey(kit), uuid);

            context.sendMessage(waiting > 0
                    ? Message.translation("server.commands.sirenscommands.kit.listEntryCooldown")
                            .param("name", kit.getName())
                            .param("duration", Text.duration(waiting))
                            .color(Text.MUTED)
                    : Message.translation("server.commands.sirenscommands.kit.listEntry")
                            .param("name", kit.getName())
                            .color(Text.ACCENT));
        }
    }

    /**
     * Whether this player may claim this kit. A kit with no permission set is
     * open to everyone.
     */
    private static boolean allowed(@Nonnull Kit kit, @Nonnull PlayerRef playerRef){
        String permission = kit.getPermission();
        return permission.isEmpty() || playerRef.hasPermission(permission);
    }

    /**
     * {@code /kit list}.
     */
    private static class KitListCmd extends AbstractPlayerCommand {

        KitListCmd(){
            super("list", "server.commands.sirenscommands.kit.list.desc");
            addAliases("ls");
        }

        @Override
        protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                               @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
            list(context, playerRef);
        }
    }

    /**
     * {@code /kit <name>}.
     */
    private static class KitClaimCmd extends AbstractPlayerCommand {

        @Nonnull
        private final RequiredArg<String> nameArg =
                withRequiredArg("name", "server.commands.sirenscommands.kit.name.desc", STRING);

        KitClaimCmd(){
            super("server.commands.sirenscommands.kit.claim.desc");
        }

        @Override
        protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                               @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
            UUID uuid = playerRef.getUuid();
            if(uuid != null){
                AfkManager.markActive(uuid);
            }

            String name = nameArg.get(context);
            Kit kit = KitManager.find(name);

            // An unknown kit and a forbidden kit get the same answer on
            // purpose: telling a player a kit exists but is not for them is an
            // invitation to ask why.
            if(kit == null || !allowed(kit, playerRef)){
                context.sendMessage(Message.translation("server.commands.sirenscommands.kit.unknown")
                        .param("name", name)
                        .color(Text.ERROR));
                return;
            }

            String cooldownKey = KitManager.cooldownKey(kit);
            long waiting = uuid == null ? 0L : Cooldowns.remaining(cooldownKey, uuid);
            if(waiting > 0){
                context.sendMessage(Message.translation("server.commands.sirenscommands.kit.cooldown")
                        .param("name", kit.getName())
                        .param("duration", Text.duration(waiting))
                        .color(Text.ERROR));
                return;
            }

            KitManager.GrantResult result = KitManager.grant(kit, ref, store);

            if(result.granted() == 0){
                context.sendMessage(Message.translation("server.commands.sirenscommands.kit.empty")
                        .param("name", kit.getName())
                        .color(Text.ERROR));
                return;
            }

            // Charged only on a kit that actually delivered something.
            if(uuid != null){
                Cooldowns.set(cooldownKey, uuid, kit.getCooldownSeconds());
            }

            context.sendMessage(Message.translation("server.commands.sirenscommands.kit.claimed")
                    .param("name", kit.getName())
                    .param("count", result.granted())
                    .color(Text.SUCCESS));

            if(result.overflowed()){
                context.sendMessage(Text.error("server.commands.sirenscommands.kit.overflow"));
            }

            if(result.unknown() != null){
                context.sendMessage(Message.translation("server.commands.sirenscommands.kit.unknownItem")
                        .param("item", result.unknown())
                        .color(Text.ERROR));
            }
        }
    }
}
