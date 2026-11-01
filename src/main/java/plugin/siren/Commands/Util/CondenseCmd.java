package plugin.siren.Commands.Util;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tidies your storage: merges partial stacks of the same item, then packs
 * everything toward the front, alphabetically.
 *
 * <p>{@code /condense} merges. {@code /sortinv} - the {@code sort}
 * sub-command - also reorders. They are one class because merging is the first
 * half of sorting, and two implementations of that would drift.</p>
 *
 * <p>Only the storage section is touched. Rearranging somebody's hotbar or
 * armor would move the sword out from under the hand reaching for it.</p>
 */
public class CondenseCmd extends AbstractPlayerCommand {

    public CondenseCmd(){
        super("condense", "server.commands.sirenscommands.condense.desc");

        // No "stack" alias: BuilderTools registers a top-level /stack command,
        // and the resolver checks real command names before aliases, so the
        // alias could never fire.
        addAliases("compact");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.condense"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_BUILDER);

        addSubCommand(new SortSubCmd());
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        run(context, store, ref, playerRef, false);
    }

    /**
     * Rewrites the storage container, merged and optionally sorted.
     *
     * @param sort {@code true} to also order the result by item id.
     */
    static void run(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                    @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, boolean sort){
        if(playerRef.getUuid() != null){
            AfkManager.markActive(playerRef.getUuid());
        }

        var storage = store.getComponent(ref, InventoryComponent.Storage.getComponentType());
        if(storage == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.condense.failed"));
            return;
        }

        ItemContainer container = storage.getInventory();
        short capacity = container.getCapacity();

        // Grouped by item id, summing quantities. Anything carrying durability,
        // metadata or its own quality is passed through untouched - merging a
        // half-worn pickaxe into a fresh one would quietly destroy the
        // difference between them. (Since engine 0.7.0 a stack can carry a
        // quality override that differs from its item's own; the condensed
        // stacks are rebuilt fresh, which would drop it.)
        Map<String, Integer> mergeable = new LinkedHashMap<>();
        List<ItemStack> passthrough = new ArrayList<>();
        int occupiedBefore = 0;

        for(short slot = 0; slot < capacity; slot++){
            ItemStack stack = container.getItemStack(slot);
            if(stack == null || stack.isEmpty()){
                continue;
            }

            occupiedBefore++;

            if(stack.getMaxDurability() > 0 || stack.getMetadata() != null
                    || stack.getQualityIndex() != stack.getItem().getQualityIndex()){
                passthrough.add(stack);
                continue;
            }

            mergeable.merge(stack.getItemId(), stack.getQuantity(), Integer::sum);
        }

        if(occupiedBefore == 0){
            context.sendMessage(Text.line("server.commands.sirenscommands.condense.nothing"));
            return;
        }

        List<Map.Entry<String, Integer>> entries = new ArrayList<>(mergeable.entrySet());
        if(sort){
            entries.sort(Map.Entry.comparingByKey(String.CASE_INSENSITIVE_ORDER));
            passthrough.sort(Comparator.comparing(ItemStack::getItemId, String.CASE_INSENSITIVE_ORDER));
        }

        // Rebuilt from empty so packing toward the front needs no slot
        // arithmetic - and so a rebuild that comes up short cannot duplicate
        // what was already written.
        container.clear();

        short slot = 0;
        int occupiedAfter = 0;

        // Each merged total is cut into stacks of the item's own max size
        // before writing. setItemStackForSlot is a raw slot write - it does
        // NOT split an over-sized stack itself, so writing the raw total
        // would persist one slot holding an illegal over-stack.
        for(Map.Entry<String, Integer> entry : entries){
            int maxStack = maxStackOf(entry.getKey());
            int left = entry.getValue();
            while(left > 0){
                int size = Math.min(left, maxStack);
                slot = write(container, slot, new ItemStack(entry.getKey(), size));
                occupiedAfter++;
                left -= size;
            }
        }
        for(ItemStack stack : passthrough){
            slot = write(container, slot, stack);
            occupiedAfter++;
        }

        context.sendMessage(Message.translation(sort
                        ? "server.commands.sirenscommands.condense.sorted"
                        : "server.commands.sirenscommands.condense.condensed")
                .param("before", occupiedBefore)
                .param("after", occupiedAfter)
                .color(Text.SUCCESS));
    }

    /**
     * The most of one item a single slot may legally hold.
     */
    private static int maxStackOf(@Nonnull String itemId){
        Item item = Item.getAssetMap().getAsset(itemId);
        return item == null ? 1 : Math.max(1, item.getMaxStack());
    }

    /**
     * Writes one stack at the given slot.
     *
     * <p>Unfiltered on purpose: everything being written came out of this
     * same container moments ago, and the container was just cleared - a
     * filtered write that refused a slot would silently destroy the stack,
     * since the transaction result of a refused set is the only record of
     * it.</p>
     *
     * @return the slot to use next.
     */
    private static short write(@Nonnull ItemContainer container, short slot, @Nonnull ItemStack stack){
        container.setItemStackForSlot(slot, stack, false);
        return (short) (slot + 1);
    }

    /**
     * {@code /condense sort}, also reachable as {@code /sortinv}.
     */
    private static class SortSubCmd extends AbstractPlayerCommand {

        SortSubCmd(){
            super("sort", "server.commands.sirenscommands.condense.sort.desc");
        }

        @Override
        protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                               @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
            run(context, store, ref, playerRef, true);
        }
    }
}
