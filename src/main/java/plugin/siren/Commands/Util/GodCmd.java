package plugin.siren.Commands.Util;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractTargetPlayerCommand;
import com.hypixel.hytale.server.core.modules.entity.component.Invulnerable;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.ECS.Components.SirenPlayerComponent;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Makes a player invulnerable, and keeps them that way across a relog.
 *
 * <p>Vanilla can do this through {@code /entity invulnerable}, but that is a
 * deep sub-command taking an entity selector, and the component it adds is not
 * persisted - so god mode silently lapses the next time the player logs in.
 * This is the top-level toggle that remembers.</p>
 *
 * <p>Re-applied on join from the persisted flag - see
 * {@link plugin.siren.Events.PlayerReadyEventSC}.</p>
 */
public class GodCmd extends AbstractTargetPlayerCommand {

    public GodCmd(){
        super("god", "server.commands.sirenscommands.god.desc");

        addAliases("godmode", "invuln");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.god"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_BUILDER);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nullable Ref<EntityStore> sourceRef,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef,
                           @Nonnull World world, @Nonnull Store<EntityStore> store){
        SirenPlayerComponent siren = store.ensureAndGetComponent(ref, SirenPlayerComponent.getComponentType());
        if(siren == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.god.failed"));
            return;
        }

        boolean enabled = !siren.hasGod();
        siren.setGod(enabled);
        apply(store, ref, enabled);

        context.sendMessage(Message.translation(enabled
                        ? "server.commands.sirenscommands.god.on"
                        : "server.commands.sirenscommands.god.off")
                .param("username", playerRef.getUsername())
                .color(enabled ? Text.SUCCESS : Text.CYAN));

        // Only tell the target separately when somebody else did this to them.
        // Compared by UUID: Ref does not override equals.
        if(!isSelf(context, playerRef)){
            playerRef.sendMessage(enabled
                    ? Text.success("server.commands.sirenscommands.god.onSelf")
                    : Text.line("server.commands.sirenscommands.god.offSelf"));
        }
    }

    /**
     * Adds or removes the engine's invulnerability component.
     *
     * <p>Shared with the join hook, so a re-applied god mode goes through
     * exactly the same call the command does.</p>
     *
     * @param store   The player's entity store.
     * @param ref     The player's entity reference.
     * @param enabled Whether they should be invulnerable.
     */
    public static void apply(@Nonnull Store<EntityStore> store, @Nonnull Ref<EntityStore> ref, boolean enabled){
        if(enabled){
            store.ensureComponent(ref, Invulnerable.getComponentType());
        } else {
            store.tryRemoveComponent(ref, Invulnerable.getComponentType());
        }
    }

    /**
     * @return {@code false} for the console, which is never the target.
     */
    private static boolean isSelf(@Nonnull CommandContext context, @Nonnull PlayerRef target){
        if(!context.isPlayer()){
            return false;
        }

        UUID senderUuid = context.senderAs(PlayerRef.class).getUuid();
        UUID targetUuid = target.getUuid();
        return senderUuid != null && senderUuid.equals(targetUuid);
    }
}
