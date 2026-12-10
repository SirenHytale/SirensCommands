package plugin.siren.ECS.Components;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.SirensCommands;
import plugin.siren.Utils.Home;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Everything Siren's Commands remembers about one player between sessions:
 * their named homes, their messaging preferences, and where they last died.
 *
 * <p>Registered with a persistence key, so it survives a restart. Every field
 * is additive with a constructor default, so a save written before a field
 * existed decodes to that default rather than failing.</p>
 *
 * <p>Playtime and last-seen are deliberately NOT here. They have to answer
 * questions about players who are offline, and an entity component only
 * exists while the player entity is loaded - those live in
 * {@link plugin.siren.Utils.Data.PlayerIndexData} instead.</p>
 */
public class SirenPlayerComponent implements Component<EntityStore> {

    public static final BuilderCodec<SirenPlayerComponent> CODEC = BuilderCodec.builder(SirenPlayerComponent.class, SirenPlayerComponent::new)
            .append(new KeyedCodec<String[]>("Homes", Codec.STRING_ARRAY),
                    (component, value) -> component.homes = value == null ? new String[0] : value,
                    (component) -> component.homes)
            .add()
            .append(new KeyedCodec<Boolean>("Accepts-Messages", Codec.BOOLEAN),
                    (component, value) -> component.acceptsMessages = value,
                    (component) -> component.acceptsMessages)
            .add()
            .append(new KeyedCodec<Boolean>("Social-Spy", Codec.BOOLEAN),
                    (component, value) -> component.socialSpy = value,
                    (component) -> component.socialSpy)
            .add()
            // The last death, for /back. Stored as loose fields rather than an
            // encoded blob because they are read individually and a missing
            // world name is the natural "no death recorded yet" signal.
            .append(new KeyedCodec<String>("Death-World", Codec.STRING),
                    (component, value) -> component.deathWorld = value,
                    (component) -> component.deathWorld)
            .add()
            .append(new KeyedCodec<Double>("Death-X", Codec.DOUBLE),
                    (component, value) -> component.deathX = value,
                    (component) -> component.deathX)
            .add()
            .append(new KeyedCodec<Double>("Death-Y", Codec.DOUBLE),
                    (component, value) -> component.deathY = value,
                    (component) -> component.deathY)
            .add()
            .append(new KeyedCodec<Double>("Death-Z", Codec.DOUBLE),
                    (component, value) -> component.deathZ = value,
                    (component) -> component.deathZ)
            .add()
            // Additive keys below. A save written before any of these existed
            // decodes with the constructor's defaults - nobody ignored, no
            // nickname, not invulnerable - which is the state those players
            // already had.
            .append(new KeyedCodec<String[]>("Ignored", Codec.STRING_ARRAY),
                    (component, value) -> component.ignored = value == null ? new String[0] : value,
                    (component) -> component.ignored)
            .add()
            .append(new KeyedCodec<String>("Nickname", Codec.STRING),
                    (component, value) -> component.nickname = value,
                    (component) -> component.nickname)
            .add()
            .append(new KeyedCodec<Boolean>("God", Codec.BOOLEAN),
                    (component, value) -> component.god = value,
                    (component) -> component.god)
            .add()
            // The Rules-Version this player last accepted; 0 = never.
            .append(new KeyedCodec<Integer>("Rules-Accepted-Version", Codec.INTEGER),
                    (component, value) -> component.rulesAcceptedVersion = value == null ? 0 : value,
                    (component) -> component.rulesAcceptedVersion)
            .add()
            .build();

    @Nonnull
    private String[] homes;
    private boolean acceptsMessages;
    private boolean socialSpy;
    @Nonnull
    private String[] ignored;
    @Nullable
    private String nickname;
    private boolean god;
    private int rulesAcceptedVersion;
    @Nullable
    private String deathWorld;
    private double deathX;
    private double deathY;
    private double deathZ;

    public static ComponentType<EntityStore, SirenPlayerComponent> getComponentType(){
        return SirensCommands.get().getSirenPlayerComponentType();
    }

    public SirenPlayerComponent(){
        this.homes = new String[0];
        // Opt-out rather than opt-in: a player who has never heard of
        // /msgtoggle should still be reachable.
        this.acceptsMessages = true;
        this.socialSpy = false;
        this.ignored = new String[0];
        this.nickname = null;
        this.god = false;
        this.deathWorld = null;
    }

    public SirenPlayerComponent(@Nonnull SirenPlayerComponent other){
        this.homes = other.homes.clone();
        this.acceptsMessages = other.acceptsMessages;
        this.socialSpy = other.socialSpy;
        this.ignored = other.ignored.clone();
        this.nickname = other.nickname;
        this.god = other.god;
        this.rulesAcceptedVersion = other.rulesAcceptedVersion;
        this.deathWorld = other.deathWorld;
        this.deathX = other.deathX;
        this.deathY = other.deathY;
        this.deathZ = other.deathZ;
    }

    @Nullable
    @Override
    public Component<EntityStore> clone(){
        return new SirenPlayerComponent(this);
    }

    // --- Rules -------------------------------------------------------------

    /** @return the rules version this player last accepted, 0 if never. */
    public int getRulesAcceptedVersion(){
        return rulesAcceptedVersion;
    }

    public void setRulesAcceptedVersion(int version){
        this.rulesAcceptedVersion = Math.max(0, version);
    }

    // --- Homes -------------------------------------------------------------

    /**
     * This player's homes, keyed by lower-cased name so lookup is
     * case-insensitive while the name a player typed is what gets displayed
     * back to them.
     *
     * <p>Entries that fail to decode are skipped rather than propagated - see
     * {@link Home#decode}.</p>
     *
     * @return a fresh map of the decoded homes, in insertion order.
     */
    @Nonnull
    public Map<String, Home> getHomes(){
        Map<String, Home> decoded = new LinkedHashMap<>();
        for(String encoded : homes){
            Home home = Home.decode(encoded);
            if(home != null){
                decoded.put(home.getName().toLowerCase(Locale.ROOT), home);
            }
        }
        return decoded;
    }

    /**
     * Replaces the stored homes wholesale.
     *
     * @param values The homes to store.
     */
    public void setHomes(@Nonnull Map<String, Home> values){
        List<String> encoded = new ArrayList<>(values.size());
        for(Home home : values.values()){
            encoded.add(home.encode());
        }
        this.homes = encoded.toArray(String[]::new);
    }

    // --- Messaging ---------------------------------------------------------

    public boolean acceptsMessages(){
        return acceptsMessages;
    }

    public void setAcceptsMessages(boolean value){
        this.acceptsMessages = value;
    }

    public boolean hasSocialSpy(){
        return socialSpy;
    }

    public void setSocialSpy(boolean value){
        this.socialSpy = value;
    }

    // --- Ignore list -------------------------------------------------------

    /**
     * The UUIDs this player has chosen not to hear from, in public chat or in
     * private messages.
     *
     * <p>Stored as UUID strings rather than names so an ignore survives the
     * ignored player renaming - which is exactly the case somebody evading an
     * ignore would try.</p>
     *
     * @return a fresh mutable set of the ignored UUIDs, malformed entries
     *         dropped.
     */
    @Nonnull
    public Set<UUID> getIgnored(){
        Set<UUID> result = new LinkedHashSet<>();
        for(String raw : ignored){
            if(raw == null || raw.isEmpty()){
                continue;
            }
            try {
                result.add(UUID.fromString(raw));
            } catch(IllegalArgumentException e){
                // A corrupt entry costs one ignore, not the whole list.
            }
        }
        return result;
    }

    /**
     * Replaces the stored ignore list wholesale.
     *
     * @param values The UUIDs to ignore.
     */
    public void setIgnored(@Nonnull Set<UUID> values){
        List<String> raw = new ArrayList<>(values.size());
        for(UUID uuid : values){
            raw.add(uuid.toString());
        }
        this.ignored = raw.toArray(String[]::new);
    }

    // --- Nickname ----------------------------------------------------------

    /**
     * @return this player's chosen display name, or {@code null} if they go by
     *         their username.
     */
    @Nullable
    public String getNickname(){
        return nickname;
    }

    /**
     * @param value The new nickname, or {@code null} to go back to the
     *              username.
     */
    public void setNickname(@Nullable String value){
        this.nickname = value;
    }

    // --- God mode ----------------------------------------------------------

    /**
     * Whether this player should be invulnerable.
     *
     * <p>Persisted so it survives a relog. The {@code Invulnerable} component
     * itself is engine-owned and not persisted by this mod - this flag is what
     * re-applies it on join.</p>
     *
     * @return {@code true} if god mode is on.
     */
    public boolean hasGod(){
        return god;
    }

    public void setGod(boolean value){
        this.god = value;
    }

    // --- Last death --------------------------------------------------------

    /**
     * @return the world the player last died in, or {@code null} if they have
     *         not died since this was first recorded.
     */
    @Nullable
    public String getDeathWorld(){
        return deathWorld;
    }

    public double getDeathX(){
        return deathX;
    }

    public double getDeathY(){
        return deathY;
    }

    public double getDeathZ(){
        return deathZ;
    }

    /**
     * Records where the player just died, for {@code /back} to return them to.
     *
     * @param worldName The world they died in.
     * @param x         The death X coordinate.
     * @param y         The death Y coordinate.
     * @param z         The death Z coordinate.
     */
    public void setDeathLocation(@Nonnull String worldName, double x, double y, double z){
        this.deathWorld = worldName;
        this.deathX = x;
        this.deathY = y;
        this.deathZ = z;
    }

    /**
     * Forgets the recorded death, so a second {@code /back} does not send the
     * player back to a grave they have already collected from.
     */
    public void clearDeathLocation(){
        this.deathWorld = null;
    }
}
