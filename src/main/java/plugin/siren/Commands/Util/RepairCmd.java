package plugin.siren.Commands.Util;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;

/**
 * Restores an item's durability to full.
 *
 * <p>{@code /repair} does the item in your active hotbar slot; {@code /repair
 * all} does everything you are carrying, armor and tools included.</p>
 */
public class RepairCmd extends AbstractPlayerCommand {

    public RepairCmd(){
        super("repair", "server.commands.sirenscommands.repair.desc");

        addAliases("fix");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.repair"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_BUILDER);

        addSubCommand(new RepairAllCmd());
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        if(playerRef.getUuid() != null){
            AfkManager.markActive(playerRef.getUuid());
        }

        var hotbar = store.getComponent(ref, InventoryComponent.Hotbar.getComponentType());
        if(hotbar == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.repair.failed"));
            return;
        }

        ItemContainer container = hotbar.getInventory();
        short slot = hotbar.getActiveSlot();

        if(slot < 0 || slot >= container.getCapacity()){
            context.sendMessage(Text.error("server.commands.sirenscommands.repair.empty"));
            return;
        }

        ItemStack stack = container.getItemStack(slot);
        if(stack == null || stack.isEmpty()){
            context.sendMessage(Text.error("server.commands.sirenscommands.repair.empty"));
            return;
        }

        if(!repairSlot(container, slot, stack)){
            context.sendMessage(Text.error("server.commands.sirenscommands.repair.notDamaged"));
            return;
        }

        context.sendMessage(Text.success("server.commands.sirenscommands.repair.repaired"));
    }

    /**
     * Restores one slot if the item in it is both damageable and damaged.
     *
     * @return {@code true} if the slot was actually changed.
     */
    private static boolean repairSlot(@Nonnull ItemContainer container, short slot, @Nonnull ItemStack stack){
        double max = stack.getMaxDurability();

        // An item with no max durability cannot wear out, so there is nothing
        // to restore - and writing one back would be a pointless container
        // update the client has to process.
        if(max <= 0 || stack.getDurability() >= max){
            return false;
        }

        container.setItemStackForSlot(slot, stack.withRestoredDurability(max));
        return true;
    }

    /**
     * {@code /repair all}.
     */
    private static class RepairAllCmd extends AbstractPlayerCommand {

        RepairAllCmd(){
            super("all", "server.commands.sirenscommands.repair.all.desc");
            addAliases("everything");
        }

        @Override
        protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                               @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
            if(playerRef.getUuid() != null){
                AfkManager.markActive(playerRef.getUuid());
            }

            int repaired = 0;

            // EVERYTHING covers armor, hotbar, utility, storage and backpack;
            // tools sit outside it and are done separately, the same split
            // vanilla's own inventory clear makes.
            repaired += repairContainer(InventoryComponent.getCombined(store, ref, InventoryComponent.EVERYTHING));

            var tools = store.getComponent(ref, InventoryComponent.Tool.getComponentType());
            if(tools != null){
                repaired += repairContainer(tools.getInventory());
            }

            context.sendMessage(repaired == 0
                    ? Text.line("server.commands.sirenscommands.repair.nothingDamaged")
                    : Message.translation("server.commands.sirenscommands.repair.repairedAll")
                            .param("count", repaired)
                            .color(Text.SUCCESS));
        }

        /**
         * @return how many slots were restored.
         */
        private static int repairContainer(@Nonnull ItemContainer container){
            int repaired = 0;
            short capacity = container.getCapacity();

            for(short slot = 0; slot < capacity; slot++){
                ItemStack stack = container.getItemStack(slot);
                if(stack == null || stack.isEmpty()){
                    continue;
                }
                if(repairSlot(container, slot, stack)){
                    repaired++;
                }
            }
            return repaired;
        }
    }
}
