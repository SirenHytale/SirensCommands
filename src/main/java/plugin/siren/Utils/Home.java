package plugin.siren.Utils;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * One named home: a world plus a position and the direction the player was
 * facing when they set it.
 *
 * <p>Homes persist as one encoded string per home inside a {@code String[]}
 * field on {@link plugin.siren.ECS.Components.SirenPlayerComponent}. That
 * choice is deliberate: {@code Codec.STRING_ARRAY} is a declared codec
 * constant and needs no nested builder codec, and each home is self-contained
 * so a single corrupt entry can be dropped without losing the rest.</p>
 *
 * <p>The field separator is the ASCII unit separator (0x1F), which no
 * command argument can carry - the tokenizer splits on whitespace and the
 * character is not typeable - so a world name containing punctuation cannot
 * break the encoding. Home names are validated on the way in by
 * {@link #isValidName}, so the separator can never reach the name field
 * either.</p>
 */
public final class Home {

    /** Field separator inside one encoded home. See the class doc for why. */
    private static final char SEPARATOR = (char) 0x1F;

    /** The longest a home name may be, so listings stay readable. */
    public static final int MAX_NAME_LENGTH = 16;

    @Nonnull
    private final String name;
    @Nonnull
    private final String worldName;
    private final double x;
    private final double y;
    private final double z;
    private final float pitch;
    private final float yaw;
    private final float roll;

    public Home(@Nonnull String name, @Nonnull String worldName,
                double x, double y, double z,
                float pitch, float yaw, float roll){
        this.name = name;
        this.worldName = worldName;
        this.x = x;
        this.y = y;
        this.z = z;
        this.pitch = pitch;
        this.yaw = yaw;
        this.roll = roll;
    }

    /**
     * Whether a player-supplied home name is acceptable.
     *
     * <p>Letters, digits, underscore and hyphen only. This is what keeps the
     * encoding safe, but it is also what keeps {@code /home <name>} typeable:
     * a name with a space in it could never be passed as a single argument
     * anyway.</p>
     *
     * @param name The candidate name.
     * @return {@code true} if the name may be used.
     */
    public static boolean isValidName(@Nullable String name){
        if(name == null || name.isEmpty() || name.length() > MAX_NAME_LENGTH){
            return false;
        }
        for(int i = 0; i < name.length(); i++){
            char c = name.charAt(i);
            boolean allowed = (c >= 'a' && c <= 'z')
                    || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9')
                    || c == '_' || c == '-';
            if(!allowed){
                return false;
            }
        }
        return true;
    }

    /**
     * Encodes this home for persistence.
     *
     * @return the encoded form, one string per home.
     */
    @Nonnull
    public String encode(){
        return name + SEPARATOR + worldName + SEPARATOR
                + x + SEPARATOR + y + SEPARATOR + z + SEPARATOR
                + pitch + SEPARATOR + yaw + SEPARATOR + roll;
    }

    /**
     * Decodes one persisted home.
     *
     * <p>Returns {@code null} rather than throwing on anything malformed. A
     * home is not worth failing a player's whole login over: the caller drops
     * the bad entry and keeps the rest.</p>
     *
     * @param encoded The encoded form produced by {@link #encode()}.
     * @return the home, or {@code null} if the entry could not be read.
     */
    @Nullable
    public static Home decode(@Nullable String encoded){
        if(encoded == null || encoded.isEmpty()){
            return null;
        }

        String[] parts = encoded.split(String.valueOf(SEPARATOR), -1);
        if(parts.length != 8){
            return null;
        }

        try {
            return new Home(parts[0], parts[1],
                    Double.parseDouble(parts[2]),
                    Double.parseDouble(parts[3]),
                    Double.parseDouble(parts[4]),
                    Float.parseFloat(parts[5]),
                    Float.parseFloat(parts[6]),
                    Float.parseFloat(parts[7]));
        } catch(NumberFormatException e){
            return null;
        }
    }

    @Nonnull
    public String getName(){
        return name;
    }

    @Nonnull
    public String getWorldName(){
        return worldName;
    }

    public double getX(){
        return x;
    }

    public double getY(){
        return y;
    }

    public double getZ(){
        return z;
    }

    public float getPitch(){
        return pitch;
    }

    public float getYaw(){
        return yaw;
    }

    public float getRoll(){
        return roll;
    }
}
