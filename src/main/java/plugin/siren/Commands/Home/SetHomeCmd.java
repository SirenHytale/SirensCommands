package plugin.siren.Commands.Home;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.ECS.Components.SirenPlayerComponent;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.Home;
import plugin.siren.Utils.HomeManager;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.STRING;

/**
 * Saves where you are standing as a named home.
 *
 * <p>Vanilla has exactly one home and it is not settable - {@code /tp home}
 * goes to your respawn point. This is the named, multiple, player-owned
 * version.</p>
 *
 * <p>Two shapes: bare {@code /sethome} saves under the default name
 * {@code home}, so a player who never wants more than one never has to think
 * about names, and {@code /sethome <name>} is a usage variant with a real
 * positional argument - the same shape {@code /home <name>} takes.</p>
 */
public class SetHomeCmd extends AbstractPlayerCommand {

    /** The name used when the player does not give one. */
    public static final String DEFAULT_HOME = "home";

    /**
     * Names that would collide with a {@code /home} sub-command.
     *
     * <p>A home called {@code list} could be created but never reached: the
     * command tree matches {@code /home list} against the sub-command before it
     * ever considers a home name. Refusing them at creation is the honest
     * version of that - better than accepting a home the player cannot
     * use.</p>
     */
    private static final Set<String> RESERVED_NAMES = Set.of("list", "ls", "delete", "remove", "del");

    public SetHomeCmd(){
        super("sethome", "server.commands.sirenscommands.sethome.desc");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.sethome"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_BUILDER);

        addUsageVariant(new SetHomeNamedCmd());
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        set(context, store, ref, playerRef, world, DEFAULT_HOME);
    }

    /**
     * {@code /sethome <name>}.
     */
    private static class SetHomeNamedCmd extends AbstractPlayerCommand {

        @Nonnull
        private final RequiredArg<String> nameArg =
                withRequiredArg("name", "server.commands.sirenscommands.sethome.name.desc", STRING);

        SetHomeNamedCmd(){
            super("server.commands.sirenscommands.sethome.desc");
        }

        @Override
        protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                               @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
            set(context, store, ref, playerRef, world, nameArg.get(context));
        }
    }

    /**
     * The whole command, shared by both shapes.
     */
    private static void set(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                            @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef,
                            @Nonnull World world, @Nonnull String name){
        if(playerRef.getUuid() != null){
            AfkManager.markActive(playerRef.getUuid());
        }

        if(!Home.isValidName(name)){
            context.sendMessage(Message.translation("server.commands.sirenscommands.sethome.badName")
                    .param("max", Home.MAX_NAME_LENGTH)
                    .color(Text.ERROR));
            return;
        }

        if(RESERVED_NAMES.contains(name.toLowerCase(Locale.ROOT))){
            context.sendMessage(Message.translation("server.commands.sirenscommands.sethome.reservedName")
                    .param("name", name)
                    .color(Text.ERROR));
            return;
        }

        SirenPlayerComponent siren = store.ensureAndGetComponent(ref, SirenPlayerComponent.getComponentType());
        if(siren == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.home.failed"));
            return;
        }

        TransformComponent transform = store.getComponent(ref, TransformComponent.getComponentType());
        HeadRotation head = store.getComponent(ref, HeadRotation.getComponentType());
        if(transform == null || head == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.home.failed"));
            return;
        }

        Map<String, Home> homes = siren.getHomes();
        String key = name.toLowerCase(Locale.ROOT);
        boolean replacing = homes.containsKey(key);

        // Only a NEW home counts against the limit. Re-setting one you already
        // have is moving it, and refusing that at the limit would mean a player
        // at their cap could never relocate a home without deleting it first.
        int limit = HomeManager.getHomeLimit(playerRef);
        if(!replacing && homes.size() >= limit){
            context.sendMessage(Message.translation("server.commands.sirenscommands.sethome.limit")
                    .param("limit", limit)
                    .color(Text.ERROR));
            return;
        }

        var position = transform.getPosition();
        var rotation = head.getRotation();

        homes.put(key, new Home(name, world.getName(),
                position.x(), position.y(), position.z(),
                rotation.pitch(), rotation.yaw(), rotation.roll()));
        siren.setHomes(homes);

        context.sendMessage(Message.translation(replacing
                        ? "server.commands.sirenscommands.sethome.moved"
                        : "server.commands.sirenscommands.sethome.created")
                .param("name", name)
                .param("used", homes.size())
                .param("limit", limit)
                .color(Text.SUCCESS));
    }
}
