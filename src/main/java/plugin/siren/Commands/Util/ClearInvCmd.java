package plugin.siren.Commands.Util;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractTargetPlayerCommand;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Empties a player's inventory, after asking twice.
 *
 * <p>The confirmation is "run it again within fifteen seconds" rather than a
 * {@code --confirm} flag. The engine offers a flag for this, but a flag is a
 * thing to learn and this mod does not use them; running the same command
 * twice needs no explanation and reads the same on every command that adopts
 * it.</p>
 *
 * <p>Console is exempt: a command typed at the server console is already
 * deliberate, and there is nobody there to be surprised.</p>
 */
public class ClearInvCmd extends AbstractTargetPlayerCommand {

    /** How long a player has to confirm before the prompt lapses. */
    private static final long CONFIRM_WINDOW_MILLIS = 15_000L;

    /** {@code sender+target -> when their prompt expires}. */
    private static final Map<String, Long> PENDING = new ConcurrentHashMap<>();

    public ClearInvCmd(){
        super("clearinv", "server.commands.sirenscommands.clearinv.desc");

        addAliases("ci", "clearinventory");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.clearinv"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_BUILDER);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nullable Ref<EntityStore> sourceRef,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef,
                           @Nonnull World world, @Nonnull Store<EntityStore> store){
        // Compared by UUID rather than by Ref: Ref does not override equals, so
        // two Refs to the same entity are only ever equal by identity, and
        // clearing your own inventory would wrongly read as clearing somebody
        // else's - including sending yourself the "a moderator did this" line.
        boolean self = isSelf(context, playerRef);

        if(context.isPlayer() && !isConfirmed(context, playerRef, self)){
            return;
        }

        InventoryComponent.getCombined(store, ref, InventoryComponent.EVERYTHING).clear();

        // EVERYTHING does not cover the tool slots, so they are cleared
        // separately - the same split vanilla's own /inventory clear makes.
        var tools = store.getComponent(ref, InventoryComponent.Tool.getComponentType());
        if(tools != null){
            tools.getInventory().clear();
        }

        context.sendMessage(self
                ? Text.success("server.commands.sirenscommands.clearinv.cleared")
                : Message.translation("server.commands.sirenscommands.clearinv.clearedOther")
                        .param("username", playerRef.getUsername())
                        .color(Text.SUCCESS));

        if(!self){
            playerRef.sendMessage(Text.error("server.commands.sirenscommands.clearinv.clearedByOther"));
        }
    }

    /**
     * Whether the sender is the player whose inventory is being cleared.
     *
     * @return {@code false} for the console, which has no inventory.
     */
    private static boolean isSelf(@Nonnull CommandContext context, @Nonnull PlayerRef target){
        if(!context.isPlayer()){
            return false;
        }

        UUID senderUuid = context.senderAs(PlayerRef.class).getUuid();
        UUID targetUuid = target.getUuid();
        return senderUuid != null && senderUuid.equals(targetUuid);
    }

    /**
     * Whether this run is the second one inside the confirmation window.
     *
     * @return {@code true} to go ahead. On {@code false} the sender has already
     *         been prompted.
     */
    private static boolean isConfirmed(@Nonnull CommandContext context, @Nonnull PlayerRef target, boolean self){
        PlayerRef sender = context.senderAs(PlayerRef.class);
        UUID senderUuid = sender.getUuid();
        UUID targetUuid = target.getUuid();
        if(senderUuid == null || targetUuid == null){
            return true;
        }

        // Keyed by both parties, so confirming a clear on one player does not
        // arm a clear on the next one the moderator names.
        String key = senderUuid + ":" + targetUuid;
        long now = System.currentTimeMillis();

        // Lapsed prompts are evicted here rather than on a timer - the map
        // only grows when this command runs, so this is the natural place,
        // and without it every prompt that was never confirmed would sit in
        // the map forever.
        PENDING.values().removeIf(expiry -> now >= expiry);

        Long expiresAt = PENDING.get(key);
        if(expiresAt != null && now < expiresAt){
            PENDING.remove(key);
            return true;
        }

        PENDING.put(key, now + CONFIRM_WINDOW_MILLIS);

        context.sendMessage(self
                ? Text.error("server.commands.sirenscommands.clearinv.confirm")
                : Message.translation("server.commands.sirenscommands.clearinv.confirmOther")
                        .param("username", target.getUsername())
                        .color(Text.ERROR));
        return false;
    }
}
