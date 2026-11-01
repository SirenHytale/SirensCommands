package plugin.siren.Commands.Util;

import com.hypixel.hytale.assetstore.map.AssetMapWithIndexes;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractTargetPlayerCommand;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatsModule;
import com.hypixel.hytale.server.core.modules.entitystats.asset.EntityStatType;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Restores a player to full.
 *
 * <p>Vanilla ships {@code /heal} as a macro that is self-only, Builder-gated,
 * and tops up Health and Stamina. This one targets another player, refills
 * Mana and Oxygen as well, and splits the permission so a moderator can be
 * given the ability to heal others without the rest of the Builder group.</p>
 *
 * <p>There is no hunger stat in Hytale - the stats are Health, Stamina, Mana
 * and Oxygen - so there is no {@code /feed} to write.</p>
 */
public class HealCmd extends AbstractTargetPlayerCommand {

    /**
     * Every stat worth topping up, in the order they are reported.
     *
     * <p>A stat this entity does not have is skipped rather than reported as a
     * failure: a modded entity without Mana is not an error.</p>
     */
    private static final String[] STATS = {"Health", "Stamina", "Mana", "Oxygen"};

    public HealCmd(){
        super("heal", "server.commands.sirenscommands.heal.desc");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.heal"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_BUILDER);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nullable Ref<EntityStore> sourceRef,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef,
                           @Nonnull World world, @Nonnull Store<EntityStore> store){
        var statMap = store.getComponent(ref, EntityStatsModule.get().getEntityStatMapComponentType());
        if(statMap == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.heal.failed"));
            return;
        }

        int restored = 0;
        for(String statName : STATS){
            int index = EntityStatType.getAssetMap().getIndex(statName);
            if(index == AssetMapWithIndexes.NOT_FOUND){
                continue;
            }

            var value = statMap.get(index);
            if(value == null){
                continue;
            }

            statMap.setStatValue(index, value.getMax());
            restored++;
        }

        if(restored == 0){
            context.sendMessage(Text.error("server.commands.sirenscommands.heal.failed"));
            return;
        }

        context.sendMessage(Message.translation("server.commands.sirenscommands.heal.healed")
                .param("username", playerRef.getUsername())
                .color(Text.SUCCESS));

        // Only tell the target separately when somebody else did this to them -
        // otherwise they get the same line twice.
        //
        // Compared by UUID rather than by Ref: Ref does not override equals, so
        // two Refs to the same entity are only ever equal by identity, and
        // healing yourself would wrongly read as healing somebody else.
        if(!isSelf(context, playerRef)){
            playerRef.sendMessage(Text.success("server.commands.sirenscommands.heal.healedByOther"));
        }
    }

    /**
     * Whether the sender is the player being healed.
     *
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
