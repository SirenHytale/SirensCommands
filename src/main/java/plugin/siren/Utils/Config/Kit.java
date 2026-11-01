package plugin.siren.Utils.Config;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;

import javax.annotation.Nullable;

/**
 * One configured kit: a named bundle of items a player can claim with
 * {@code /kit <name>}, optionally gated behind a permission and a cooldown.
 *
 * <p>Items are written as {@code "ItemId Quantity"} strings, one per entry, so
 * a server owner can edit the list without needing a nested object per item.
 * A missing or unparsable quantity is treated as 1 - see
 * {@link plugin.siren.Utils.KitManager}.</p>
 */
public class Kit {

    public static final BuilderCodec<Kit> CODEC = BuilderCodec.builder(Kit.class, Kit::new)
            .append(new KeyedCodec<String>("Name", Codec.STRING),
                    (kit, value) -> kit.name = value,
                    (kit) -> kit.name)
            .add()
            .append(new KeyedCodec<String>("Permission", Codec.STRING),
                    (kit, value) -> kit.permission = value,
                    (kit) -> kit.permission)
            .add()
            .append(new KeyedCodec<Integer>("CooldownSeconds", Codec.INTEGER),
                    (kit, value) -> kit.cooldownSeconds = value,
                    (kit) -> kit.cooldownSeconds)
            .add()
            .append(new KeyedCodec<String[]>("Items", Codec.STRING_ARRAY),
                    (kit, value) -> kit.items = value == null ? new String[0] : value,
                    (kit) -> kit.items)
            .add()
            .build();

    @Nullable
    private String name;
    /**
     * Empty means "no permission required". A kit nobody can claim is worse
     * than a kit everybody can, and an owner who wants it gated will say so.
     */
    private String permission = "";
    /** Zero means the kit can be claimed as often as the player likes. */
    private int cooldownSeconds = 0;
    private String[] items = new String[0];

    public Kit(){
    }

    public Kit(String name, String permission, int cooldownSeconds, String[] items){
        this.name = name;
        this.permission = permission;
        this.cooldownSeconds = cooldownSeconds;
        this.items = items;
    }

    @Nullable
    public String getName(){
        return name;
    }

    public String getPermission(){
        return permission == null ? "" : permission;
    }

    public int getCooldownSeconds(){
        return cooldownSeconds;
    }

    public String[] getItems(){
        return items == null ? new String[0] : items;
    }
}
