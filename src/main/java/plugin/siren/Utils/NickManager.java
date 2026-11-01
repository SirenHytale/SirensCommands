package plugin.siren.Utils;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.modules.entity.component.DisplayNameComponent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Player nicknames: the live name-to-show cache, and the rules about what a
 * nickname may look like.
 *
 * <p>The cache exists for the same reason the messaging one does - chat is an
 * async event, so the formatter cannot read an entity component. It also lets
 * {@code /realname} answer without touching anybody's world thread.</p>
 *
 * <p>Setting a nickname puts a fresh {@link DisplayNameComponent} on the
 * player, which vanilla {@code /who} already reads - so nicknames show up
 * there for free.</p>
 */
public final class NickManager {

    /** Long enough to be a name, short enough not to be a banner. */
    public static final int MAX_LENGTH = 16;
    /** The shortest name worth having. */
    public static final int MIN_LENGTH = 3;
    /**
     * The longest a nickname may be WITH its color codes. Bounds how many
     * child messages {@link #render} can produce, since the chat formatter
     * renders the name on every line the player speaks.
     */
    public static final int MAX_RAW_LENGTH = 48;

    /** The color code marker a player types, e.g. {@code &a}. */
    private static final char COLOR_MARKER = '&';

    /** uuid -> their nickname. Absent means they go by their username. */
    private static final Map<UUID, String> NICKNAMES = new ConcurrentHashMap<>();
    /** lower-cased nickname -> uuid, for /realname and uniqueness. */
    private static final Map<String, UUID> BY_NICK = new ConcurrentHashMap<>();

    private NickManager(){
    }

    /**
     * Whether a proposed nickname is acceptable, ignoring any color codes.
     *
     * <p>Letters, digits and underscore only. Punctuation and spaces are
     * refused because a nickname is used as a name in chat and in
     * {@code /msg} - one that cannot be typed back is not usable.</p>
     *
     * @param nickname The candidate, with color codes already stripped.
     * @return {@code true} if it may be used.
     */
    public static boolean isValid(@Nullable String nickname){
        if(nickname == null || nickname.length() < MIN_LENGTH || nickname.length() > MAX_LENGTH){
            return false;
        }
        for(int i = 0; i < nickname.length(); i++){
            char c = nickname.charAt(i);
            boolean allowed = (c >= 'a' && c <= 'z')
                    || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9')
                    || c == '_';
            if(!allowed){
                return false;
            }
        }
        return true;
    }

    /**
     * Removes {@code &x} color codes from a nickname, leaving the letters.
     *
     * <p>Only sequences {@link #render} actually treats as codes are removed.
     * The two must agree on what a code is: if this stripped {@code &z} but
     * render printed it, the name that passed validation would not be the name
     * shown in chat.</p>
     *
     * @param raw The nickname as typed.
     * @return the visible text alone.
     */
    @Nonnull
    public static String stripColors(@Nonnull String raw){
        StringBuilder out = new StringBuilder(raw.length());
        for(int i = 0; i < raw.length(); i++){
            char c = raw.charAt(i);
            if(c == COLOR_MARKER && i + 1 < raw.length() && colorFor(raw.charAt(i + 1)) != null){
                // Skip the marker and the code character after it.
                i++;
                continue;
            }
            out.append(c);
        }
        return out.toString();
    }

    /**
     * Whether a nickname carries any color codes, so the caller can require a
     * permission for it.
     *
     * @param raw The nickname as typed.
     * @return {@code true} if at least one code is present.
     */
    public static boolean hasColors(@Nonnull String raw){
        return !stripColors(raw).equals(raw);
    }

    /**
     * Whether this nickname is already taken by somebody else.
     *
     * @param nickname The stripped nickname.
     * @param self     The player asking, who may of course keep their own.
     * @return {@code true} if another player already goes by it.
     */
    public static boolean isTaken(@Nonnull String nickname, @Nonnull UUID self){
        UUID owner = BY_NICK.get(nickname.toLowerCase(Locale.ROOT));
        return owner != null && !owner.equals(self);
    }

    /**
     * @param player The player.
     * @return their nickname as typed (color codes included), or {@code null}.
     */
    @Nullable
    public static String getNickname(@Nonnull UUID player){
        return NICKNAMES.get(player);
    }

    /**
     * Looks up who is behind a nickname, for {@code /realname}.
     *
     * @param nickname The nickname, without color codes.
     * @return the player's UUID, or {@code null} if nobody goes by it.
     */
    @Nullable
    public static UUID resolve(@Nonnull String nickname){
        return BY_NICK.get(nickname.toLowerCase(Locale.ROOT));
    }

    /**
     * Puts a nickname into the live cache, or removes it.
     *
     * @param player   The player.
     * @param nickname Their nickname as typed, or {@code null} to clear.
     */
    public static void cache(@Nonnull UUID player, @Nullable String nickname){
        String previous = nickname == null ? NICKNAMES.remove(player) : NICKNAMES.put(player, nickname);

        if(previous != null){
            BY_NICK.remove(stripColors(previous).toLowerCase(Locale.ROOT), player);
        }
        if(nickname != null){
            BY_NICK.put(stripColors(nickname).toLowerCase(Locale.ROOT), player);
        }
    }

    /**
     * Forgets a departing player.
     *
     * @param player The departing player.
     */
    public static void clear(@Nonnull UUID player){
        String nickname = NICKNAMES.remove(player);
        if(nickname != null){
            BY_NICK.remove(stripColors(nickname).toLowerCase(Locale.ROOT), player);
        }
    }

    /**
     * Renders a nickname into a colored {@link Message}.
     *
     * <p>Split into runs at each color code, because one {@code Message} holds
     * exactly one color - a multi-colored name has to be composed from
     * children.</p>
     *
     * @param raw      The nickname as typed.
     * @param fallback The color to start in.
     * @return the rendered name.
     */
    @Nonnull
    public static Message render(@Nonnull String raw, @Nonnull Color fallback){
        Message out = Message.empty();
        StringBuilder run = new StringBuilder();
        Color current = fallback;

        for(int i = 0; i < raw.length(); i++){
            char c = raw.charAt(i);

            if(c == COLOR_MARKER && i + 1 < raw.length()){
                Color next = colorFor(raw.charAt(i + 1));
                if(next != null){
                    if(run.length() > 0){
                        out.insert(Message.raw(run.toString()).color(current));
                        run.setLength(0);
                    }
                    current = next;
                    i++;
                    continue;
                }
            }
            run.append(c);
        }

        if(run.length() > 0){
            out.insert(Message.raw(run.toString()).color(current));
        }
        return out;
    }

    /**
     * The palette a {@code &x} code maps to.
     *
     * @param code The character after the marker.
     * @return the color, or {@code null} if the code means nothing.
     */
    @Nullable
    private static Color colorFor(char code){
        return switch(Character.toLowerCase(code)){
            case '0' -> new Color(0x000000);
            case '1' -> new Color(0x2E4FCC);
            case '2' -> new Color(0x2FA34A);
            case '3' -> new Color(0x2FA3A3);
            case '4' -> new Color(0xB03030);
            case '5' -> new Color(0x8E44AD);
            case '6' -> new Color(0xE0A030);
            case '7' -> new Color(0xA0A0A0);
            case '8' -> new Color(0x505050);
            case '9' -> new Color(0x5A7FE0);
            case 'a' -> new Color(0x66DD77);
            case 'b' -> new Color(0x66DDDD);
            case 'c' -> new Color(0xE05555);
            case 'd' -> new Color(0xDD77DD);
            case 'e' -> new Color(0xEEDD66);
            case 'f' -> new Color(0xFFFFFF);
            default -> null;
        };
    }

    /**
     * Writes a nickname onto the player's entity so vanilla surfaces that read
     * {@link DisplayNameComponent} - {@code /who} among them - show it too.
     *
     * <p>Must be called on the player's world thread. A {@code null} nickname
     * puts an empty component rather than removing the type, since the engine
     * treats a null display name as "use the username".</p>
     *
     * @param store    The player's entity store.
     * @param ref      The player's entity reference.
     * @param nickname The nickname as typed, or {@code null} to clear.
     */
    public static void applyDisplayName(@Nonnull Store<EntityStore> store, @Nonnull Ref<EntityStore> ref,
                                        @Nullable String nickname){
        Message rendered = nickname == null ? null : render(nickname, Color.WHITE);
        store.putComponent(ref, DisplayNameComponent.getComponentType(), new DisplayNameComponent(rendered));
    }
}
