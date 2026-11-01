package plugin.siren.Utils;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.SirensCommands;
import plugin.siren.Utils.Config.Kit;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Locale;

/**
 * Looks kits up and hands them out.
 *
 * <p>Vanilla ships three {@code Kit_*} macro commands as examples and nothing
 * that resembles a kit system - no naming, no permissions, no cooldowns. This
 * is that system, driven entirely by the {@code Kits} block in the config.</p>
 */
public final class KitManager {

    /** The cooldown namespace prefix, so two kits keep separate clocks. */
    private static final String COOLDOWN_PREFIX = "kit:";

    private KitManager(){
    }

    /**
     * Finds a configured kit by name, case-insensitively.
     *
     * @param name The kit name.
     * @return the kit, or {@code null} if no kit by that name is configured.
     */
    @Nullable
    public static Kit find(@Nonnull String name){
        for(Kit kit : SirensCommands.getConfig().getKits()){
            String kitName = kit.getName();
            if(kitName != null && kitName.equalsIgnoreCase(name)){
                return kit;
            }
        }
        return null;
    }

    /**
     * The cooldown namespace for one kit.
     *
     * @param kit The kit.
     * @return a key unique to that kit.
     */
    @Nonnull
    public static String cooldownKey(@Nonnull Kit kit){
        return COOLDOWN_PREFIX + String.valueOf(kit.getName()).toLowerCase(Locale.ROOT);
    }

    /**
     * The result of trying to hand a kit over.
     *
     * @param granted   How many stacks made it into the inventory.
     * @param unknown   The first unrecognized item id, or {@code null} if every
     *                  id resolved. Reported so an owner sees their typo rather
     *                  than a kit that silently comes up short.
     * @param overflowed Whether at least one stack did not fit.
     */
    public record GrantResult(int granted, @Nullable String unknown, boolean overflowed) {
    }

    /**
     * Puts a kit's items into a player's inventory.
     *
     * <p>Must be called on the player's world thread.</p>
     *
     * @param kit   The kit to grant.
     * @param ref   The player's entity reference.
     * @param store The player's entity store.
     * @return what happened, so the caller can report it accurately.
     */
    @Nonnull
    public static GrantResult grant(@Nonnull Kit kit, @Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store){
        int granted = 0;
        String unknown = null;
        boolean overflowed = false;

        for(String entry : kit.getItems()){
            if(entry == null || entry.isBlank()){
                continue;
            }

            // "ItemId Quantity", with the quantity optional. Split on the LAST
            // space so an item id containing one is still read correctly.
            String trimmed = entry.strip();
            String itemId = trimmed;
            int quantity = 1;

            int split = trimmed.lastIndexOf(' ');
            if(split > 0){
                try {
                    quantity = Integer.parseInt(trimmed.substring(split + 1).strip());
                    itemId = trimmed.substring(0, split).strip();
                } catch(NumberFormatException e){
                    // Not a quantity - the whole entry is the item id, and the
                    // asset lookup below decides whether it is a real one.
                    quantity = 1;
                    itemId = trimmed;
                }
            }

            if(quantity < 1){
                quantity = 1;
            }

            Item item = Item.getAssetMap().getAsset(itemId);
            if(item == null){
                if(unknown == null){
                    unknown = itemId;
                }
                continue;
            }

            var transaction = Player.giveItem(new ItemStack(item.getId(), quantity), ref, store);
            var remainder = transaction.getRemainder();
            if(remainder != null && !remainder.isEmpty()){
                overflowed = true;
                if(remainder.getQuantity() >= quantity){
                    // Nothing entered the inventory - giveItem does not drop
                    // the remainder into the world, so this entry delivered
                    // nothing and must not count as granted. A full inventory
                    // otherwise reads as a successful claim and charges the
                    // cooldown for items the player never received.
                    continue;
                }
            }

            granted++;
        }

        return new GrantResult(granted, unknown, overflowed);
    }
}
