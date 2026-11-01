package plugin.siren.Utils;

import com.hypixel.hytale.server.core.Message;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.concurrent.TimeUnit;

/**
 * The mod's shared look: one palette and the handful of formatters every
 * command needs, so a message written in one command reads the same as the
 * next one.
 *
 * <p>Colors are deliberately few. CYAN is the mod's own voice (headers,
 * confirmations), ACCENT highlights the one value a line is actually about,
 * MUTED carries the supporting detail, and ERROR is the only red - a player who
 * sees red should always be looking at something that did not happen.</p>
 */
public final class Text {

    /** The mod's voice - headers and ordinary confirmations. */
    public static final Color CYAN = new Color(0x4DD0E1);
    /** The one value a line is about: a player name, a home name, a number. */
    public static final Color ACCENT = new Color(0x80DEEA);
    /** Supporting detail that should not compete with the accent. */
    public static final Color MUTED = new Color(0x90A4AE);
    /** Something did not happen. */
    public static final Color ERROR = new Color(0xEF5350);
    /** Something happened that the player wanted. */
    public static final Color SUCCESS = new Color(0x81C784);
    /** A private message, distinct from ordinary chat at a glance. */
    public static final Color WHISPER = new Color(0xCE93D8);

    private Text(){
    }

    /**
     * A localized line in the mod's own voice.
     *
     * @param key The {@code server.}-prefixed translation key.
     * @return the message, colored {@link #CYAN}.
     */
    @Nonnull
    public static Message line(@Nonnull String key){
        return Message.translation(key).color(CYAN);
    }

    /**
     * A localized failure line.
     *
     * @param key The {@code server.}-prefixed translation key.
     * @return the message, colored {@link #ERROR}.
     */
    @Nonnull
    public static Message error(@Nonnull String key){
        return Message.translation(key).color(ERROR);
    }

    /**
     * A localized success line.
     *
     * @param key The {@code server.}-prefixed translation key.
     * @return the message, colored {@link #SUCCESS}.
     */
    @Nonnull
    public static Message success(@Nonnull String key){
        return Message.translation(key).color(SUCCESS);
    }

    /**
     * A section header, used by the listing commands so they all open the same
     * way.
     *
     * @param key The {@code server.}-prefixed translation key.
     * @return the message, colored {@link #CYAN} and bold.
     */
    @Nonnull
    public static Message header(@Nonnull String key){
        return Message.translation(key).color(CYAN).bold(true);
    }

    /**
     * Formats a duration the way a player would say it: the two largest units
     * that are non-zero, and never more than two, so "2d 4h" rather than
     * "2d 4h 13m 7s". A duration under a minute reads as seconds.
     *
     * @param millis The duration in milliseconds. Negative values are clamped to zero.
     * @return a short human-readable duration.
     */
    @Nonnull
    public static String duration(long millis){
        if(millis < 0){
            millis = 0;
        }

        long days = TimeUnit.MILLISECONDS.toDays(millis);
        long hours = TimeUnit.MILLISECONDS.toHours(millis) % 24;
        long minutes = TimeUnit.MILLISECONDS.toMinutes(millis) % 60;
        long seconds = TimeUnit.MILLISECONDS.toSeconds(millis) % 60;

        if(days > 0){
            return hours > 0 ? days + "d " + hours + "h" : days + "d";
        }
        if(hours > 0){
            return minutes > 0 ? hours + "h " + minutes + "m" : hours + "h";
        }
        if(minutes > 0){
            return seconds > 0 ? minutes + "m " + seconds + "s" : minutes + "m";
        }
        return seconds + "s";
    }

    /**
     * Formats "how long ago" for a past timestamp, or {@code now} for anything
     * within the last few seconds so a just-happened event does not read as
     * "0s ago".
     *
     * @param epochMillis The past wall-clock timestamp.
     * @return a short relative description, without the word "ago".
     */
    @Nonnull
    public static String ago(long epochMillis){
        long elapsed = System.currentTimeMillis() - epochMillis;
        if(elapsed < 5000L){
            return "just now";
        }
        return duration(elapsed) + " ago";
    }

    /**
     * Formats a block position for display. Coordinates are floored rather than
     * rounded so the number matches the block a player is standing in.
     *
     * @param x The world X coordinate.
     * @param y The world Y coordinate.
     * @param z The world Z coordinate.
     * @return the position as {@code x, y, z}.
     */
    @Nonnull
    public static String position(double x, double y, double z){
        return (long) Math.floor(x) + ", " + (long) Math.floor(y) + ", " + (long) Math.floor(z);
    }
}
