package plugin.siren.Utils.Config;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;

/**
 * Every knob Siren's Commands exposes, written to {@code Config.json} in the
 * plugin's data folder.
 *
 * <p>Defaults are chosen so a server owner who never opens this file gets a
 * sensible small-server experience: teleport requests that expire, homes that
 * are limited but not stingy, AFK that marks but never kicks, and no kits
 * until they define some.</p>
 *
 * <p>Every field is additive with a Java-side default, so a config written by
 * an earlier version decodes with the new keys at their defaults rather than
 * failing to load.</p>
 */
public class SirensConfig {

    public static final BuilderCodec<SirensConfig> CODEC = BuilderCodec.builder(SirensConfig.class, SirensConfig::new)
            // --- Teleport requests ---
            .append(new KeyedCodec<Integer>("Tpa-Expiry-Seconds", Codec.INTEGER),
                    (config, value) -> config.tpaExpirySeconds = value,
                    (config) -> config.tpaExpirySeconds)
            .add()
            .append(new KeyedCodec<Integer>("Tpa-Warmup-Seconds", Codec.INTEGER),
                    (config, value) -> config.tpaWarmupSeconds = value,
                    (config) -> config.tpaWarmupSeconds)
            .add()
            .append(new KeyedCodec<Boolean>("Tpa-Cancel-On-Move", Codec.BOOLEAN),
                    (config, value) -> config.tpaCancelOnMove = value,
                    (config) -> config.tpaCancelOnMove)
            .add()
            .append(new KeyedCodec<Boolean>("Tpa-Cancel-On-Damage", Codec.BOOLEAN),
                    (config, value) -> config.tpaCancelOnDamage = value,
                    (config) -> config.tpaCancelOnDamage)
            .add()
            // --- Homes ---
            .append(new KeyedCodec<Integer>("Homes-Default-Limit", Codec.INTEGER),
                    (config, value) -> config.homesDefaultLimit = value,
                    (config) -> config.homesDefaultLimit)
            .add()
            .append(new KeyedCodec<Integer>("Homes-Max-Limit", Codec.INTEGER),
                    (config, value) -> config.homesMaxLimit = value,
                    (config) -> config.homesMaxLimit)
            .add()
            // --- AFK ---
            .append(new KeyedCodec<Integer>("Afk-Auto-Minutes", Codec.INTEGER),
                    (config, value) -> config.afkAutoMinutes = value,
                    (config) -> config.afkAutoMinutes)
            .add()
            .append(new KeyedCodec<Integer>("Afk-Kick-Minutes", Codec.INTEGER),
                    (config, value) -> config.afkKickMinutes = value,
                    (config) -> config.afkKickMinutes)
            .add()
            .append(new KeyedCodec<Boolean>("Afk-Broadcast", Codec.BOOLEAN),
                    (config, value) -> config.afkBroadcast = value,
                    (config) -> config.afkBroadcast)
            .add()
            // --- Random teleport ---
            .append(new KeyedCodec<Boolean>("Rtp-Enabled", Codec.BOOLEAN),
                    (config, value) -> config.rtpEnabled = value,
                    (config) -> config.rtpEnabled)
            .add()
            .append(new KeyedCodec<Integer>("Rtp-Min-Radius", Codec.INTEGER),
                    (config, value) -> config.rtpMinRadius = value,
                    (config) -> config.rtpMinRadius)
            .add()
            .append(new KeyedCodec<Integer>("Rtp-Max-Radius", Codec.INTEGER),
                    (config, value) -> config.rtpMaxRadius = value,
                    (config) -> config.rtpMaxRadius)
            .add()
            .append(new KeyedCodec<Integer>("Rtp-Cooldown-Seconds", Codec.INTEGER),
                    (config, value) -> config.rtpCooldownSeconds = value,
                    (config) -> config.rtpCooldownSeconds)
            .add()
            .append(new KeyedCodec<Integer>("Rtp-Max-Attempts", Codec.INTEGER),
                    (config, value) -> config.rtpMaxAttempts = value,
                    (config) -> config.rtpMaxAttempts)
            .add()
            // --- Weather shortcuts ---
            // Zone-named because every weather asset in the game is: there is no
            // generic "rain". Zone1 is the starting zone, so these are what a
            // default world wants; a server built in another zone retargets them
            // here rather than in code.
            .append(new KeyedCodec<String>("Weather-Sun-Id", Codec.STRING),
                    (config, value) -> config.weatherSunId = value,
                    (config) -> config.weatherSunId)
            .add()
            .append(new KeyedCodec<String>("Weather-Rain-Id", Codec.STRING),
                    (config, value) -> config.weatherRainId = value,
                    (config) -> config.weatherRainId)
            .add()
            .append(new KeyedCodec<String>("Weather-Storm-Id", Codec.STRING),
                    (config, value) -> config.weatherStormId = value,
                    (config) -> config.weatherStormId)
            .add()
            // --- MOTD and rules ---
            .append(new KeyedCodec<Boolean>("Motd-Show-On-Join", Codec.BOOLEAN),
                    (config, value) -> config.motdShowOnJoin = value,
                    (config) -> config.motdShowOnJoin)
            .add()
            .append(new KeyedCodec<String[]>("Motd-Lines", Codec.STRING_ARRAY),
                    (config, value) -> config.motdLines = value == null ? new String[0] : value,
                    (config) -> config.motdLines)
            .add()
            .append(new KeyedCodec<String[]>("Rules-Lines", Codec.STRING_ARRAY),
                    (config, value) -> config.rulesLines = value == null ? new String[0] : value,
                    (config) -> config.rulesLines)
            .add()
            .append(new KeyedCodec<Boolean>("Rules-Show-On-Join", Codec.BOOLEAN),
                    (config, value) -> config.rulesShowOnJoin = value,
                    (config) -> config.rulesShowOnJoin)
            .add()
            .append(new KeyedCodec<Integer>("Rules-Version", Codec.INTEGER),
                    (config, value) -> config.rulesVersion = value,
                    (config) -> config.rulesVersion)
            .add()
            .append(new KeyedCodec<Boolean>("Motd-Season-Line", Codec.BOOLEAN),
                    (config, value) -> config.motdSeasonLine = value,
                    (config) -> config.motdSeasonLine)
            .add()
            // --- Kits ---
            .append(new KeyedCodec<Kit[]>("Kits", ArrayCodec.ofBuilderCodec(Kit.CODEC, Kit[]::new)),
                    (config, value) -> config.kits = value == null ? new Kit[0] : value,
                    (config) -> config.kits)
            .add()
            // --- Broadcast ---
            .append(new KeyedCodec<String>("Broadcast-Prefix", Codec.STRING),
                    (config, value) -> config.broadcastPrefix = value,
                    (config) -> config.broadcastPrefix)
            .add()
            .append(new KeyedCodec<Integer>("Broadcast-Title-Seconds", Codec.INTEGER),
                    (config, value) -> config.broadcastTitleSeconds = value,
                    (config) -> config.broadcastTitleSeconds)
            .add()
            .append(new KeyedCodec<Boolean>("Broadcast-Title-Major", Codec.BOOLEAN),
                    (config, value) -> config.broadcastTitleMajor = value,
                    (config) -> config.broadcastTitleMajor)
            .add()
            .append(new KeyedCodec<Boolean>("Broadcast-Title-Chat-Copy", Codec.BOOLEAN),
                    (config, value) -> config.broadcastTitleChatCopy = value,
                    (config) -> config.broadcastTitleChatCopy)
            .add()
            // --- World presets ---
            .append(new KeyedCodec<WorldPreset[]>("World-Presets", ArrayCodec.ofBuilderCodec(WorldPreset.CODEC, WorldPreset[]::new)),
                    (config, value) -> config.worldPresets = value == null ? new WorldPreset[0] : value,
                    (config) -> config.worldPresets)
            .add()
            .append(new KeyedCodec<String>("Lockdown-World-Preset", Codec.STRING),
                    (config, value) -> config.lockdownWorldPreset = value,
                    (config) -> config.lockdownWorldPreset)
            .add()
            // --- Update checker ---
            .append(new KeyedCodec<Boolean>("New-Version-Message", Codec.BOOLEAN),
                    (config, value) -> config.newVersionMessage = value,
                    (config) -> config.newVersionMessage)
            .add()
            .build();

    private int tpaExpirySeconds = 60;
    // Zero by default: a warmup is a safety feature for PvP servers and an
    // annoyance everywhere else, so it is opt-in.
    private int tpaWarmupSeconds = 0;
    private boolean tpaCancelOnMove = true;
    private boolean tpaCancelOnDamage = true;

    private int homesDefaultLimit = 3;
    // The ceiling the permission ladder is allowed to reach. Bounded so a
    // wildcard permission cannot hand somebody an unbounded home list.
    private int homesMaxLimit = 50;

    private int afkAutoMinutes = 5;
    // Zero disables the idle kick entirely, which is the right default: a
    // small server would rather keep a sleeping player than free the slot.
    private int afkKickMinutes = 0;
    private boolean afkBroadcast = true;

    private boolean rtpEnabled = true;
    private int rtpMinRadius = 500;
    private int rtpMaxRadius = 5000;
    private int rtpCooldownSeconds = 120;
    private int rtpMaxAttempts = 12;

    private String weatherSunId = "Zone1_Sunny";
    private String weatherRainId = "Zone1_Rain";
    private String weatherStormId = "Zone1_Storm";

    private boolean motdShowOnJoin = true;
    private String[] motdLines = new String[0];
    private String[] rulesLines = new String[0];
    // On by default: the page only appears when rules are actually written,
    // and a server that wrote rules wants new players to see them.
    private boolean rulesShowOnJoin = true;
    // Raise it after editing the rules and everybody is asked to accept again.
    private int rulesVersion = 1;
    private boolean motdSeasonLine = true;

    private Kit[] kits = new Kit[0];

    private String broadcastPrefix = "[Broadcast]";
    private int broadcastTitleSeconds = 5;
    private boolean broadcastTitleMajor = false;
    // On by default: a title fades, and a player who looked away should still
    // be able to read what was announced.
    private boolean broadcastTitleChatCopy = true;

    private WorldPreset[] worldPresets = WorldPreset.defaults();
    // Empty by default: /lockdown keeps its old meaning (no new joins) until an
    // owner names a preset here.
    private String lockdownWorldPreset = "";

    // On by default: the notice only ever reaches admins, and an outdated
    // moderation mod is worth a line of chat.
    private boolean newVersionMessage = true;

    public SirensConfig(){
    }

    public int getTpaExpirySeconds(){
        return Math.max(5, tpaExpirySeconds);
    }

    public int getTpaWarmupSeconds(){
        return Math.max(0, tpaWarmupSeconds);
    }

    public boolean isTpaCancelOnMove(){
        return tpaCancelOnMove;
    }

    public boolean isTpaCancelOnDamage(){
        return tpaCancelOnDamage;
    }

    public int getHomesDefaultLimit(){
        return Math.max(0, homesDefaultLimit);
    }

    public int getHomesMaxLimit(){
        return Math.max(getHomesDefaultLimit(), homesMaxLimit);
    }

    public int getAfkAutoMinutes(){
        return Math.max(0, afkAutoMinutes);
    }

    public int getAfkKickMinutes(){
        return Math.max(0, afkKickMinutes);
    }

    public boolean isAfkBroadcast(){
        return afkBroadcast;
    }

    public boolean isRtpEnabled(){
        return rtpEnabled;
    }

    public int getRtpMinRadius(){
        return Math.max(0, rtpMinRadius);
    }

    /**
     * @return the outer radius, always at least one block beyond the inner one
     *         so the random range can never be empty.
     */
    public int getRtpMaxRadius(){
        return Math.max(getRtpMinRadius() + 1, rtpMaxRadius);
    }

    public int getRtpCooldownSeconds(){
        return Math.max(0, rtpCooldownSeconds);
    }

    public int getRtpMaxAttempts(){
        return Math.max(1, rtpMaxAttempts);
    }

    public String getWeatherSunId(){
        return weatherSunId;
    }

    public String getWeatherRainId(){
        return weatherRainId;
    }

    public String getWeatherStormId(){
        return weatherStormId;
    }

    public boolean isMotdShowOnJoin(){
        return motdShowOnJoin;
    }

    public String[] getMotdLines(){
        return motdLines == null ? new String[0] : motdLines;
    }

    public String[] getRulesLines(){
        return rulesLines == null ? new String[0] : rulesLines;
    }

    public boolean isRulesShowOnJoin(){
        return rulesShowOnJoin;
    }

    /** @return the current rules version, never below 1. */
    public int getRulesVersion(){
        return Math.max(1, rulesVersion);
    }

    public boolean isMotdSeasonLine(){
        return motdSeasonLine;
    }

    /** @return how long an on-screen announcement stays up, 1 to 30 seconds. */
    public int getBroadcastTitleSeconds(){
        return Math.min(30, Math.max(1, broadcastTitleSeconds));
    }

    public boolean isBroadcastTitleMajor(){
        return broadcastTitleMajor;
    }

    public boolean isBroadcastTitleChatCopy(){
        return broadcastTitleChatCopy;
    }

    public WorldPreset[] getWorldPresets(){
        return worldPresets == null ? new WorldPreset[0] : worldPresets;
    }

    public String getLockdownWorldPreset(){
        return lockdownWorldPreset == null ? "" : lockdownWorldPreset.strip();
    }

    public Kit[] getKits(){
        return kits == null ? new Kit[0] : kits;
    }

    public String getBroadcastPrefix(){
        return broadcastPrefix == null ? "" : broadcastPrefix;
    }

    /**
     * @return whether a joining admin should be told in game when a newer
     *         release of this mod exists.
     */
    public boolean isNewVersionMessage(){
        return newVersionMessage;
    }
}
