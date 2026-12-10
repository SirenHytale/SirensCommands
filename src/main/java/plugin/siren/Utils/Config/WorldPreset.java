package plugin.siren.Utils.Config;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * A named bundle of world settings an admin applies in one go with
 * {@code /worldpreset <name>}, and that {@code /lockdown} can apply on its own.
 *
 * <p>Every setting is optional. A key left out of the preset (decoded as
 * {@code null}) is not touched when the preset is applied, so a "PvP" preset
 * that only says {@code "Pvp": true} leaves spawning, time and the rest as
 * they are.</p>
 *
 * <p>Only settings the engine reads live are offered (Server 0.8.0-pre.8:
 * {@code DamageSystems} reads PvP and fall damage per hit, the NPC systems read
 * the spawn and freeze flags per tick, {@code WorldTimeResource} broadcasts a
 * pause change on its next tick, and the model plugin re-evaluates seasonal
 * looks when asked). The gameplay config and default game mode are left out on
 * purpose: they are sent to a client when it joins, so changing them under
 * players already online would leave them out of step.</p>
 *
 * <p>The same shape doubles as the record of what a world looked like before
 * {@code /lockdown} changed it ({@code Name} then holds the world's name), so
 * lifting the lockdown puts back exactly the settings it changed and nothing
 * else.</p>
 */
public class WorldPreset {

    public static final BuilderCodec<WorldPreset> CODEC = BuilderCodec.builder(WorldPreset.class, WorldPreset::new)
            .append(new KeyedCodec<String>("Name", Codec.STRING),
                    (preset, value) -> preset.name = value,
                    (preset) -> preset.name)
            .add()
            .append(new KeyedCodec<String>("Description", Codec.STRING),
                    (preset, value) -> preset.description = value,
                    (preset) -> preset.description)
            .add()
            .append(new KeyedCodec<Boolean>("Pvp", Codec.BOOLEAN),
                    (preset, value) -> preset.pvp = value,
                    (preset) -> preset.pvp)
            .add()
            .append(new KeyedCodec<Boolean>("Fall-Damage", Codec.BOOLEAN),
                    (preset, value) -> preset.fallDamage = value,
                    (preset) -> preset.fallDamage)
            .add()
            .append(new KeyedCodec<Boolean>("Npc-Spawning", Codec.BOOLEAN),
                    (preset, value) -> preset.npcSpawning = value,
                    (preset) -> preset.npcSpawning)
            .add()
            .append(new KeyedCodec<Boolean>("Freeze-Npcs", Codec.BOOLEAN),
                    (preset, value) -> preset.freezeNpcs = value,
                    (preset) -> preset.freezeNpcs)
            .add()
            .append(new KeyedCodec<Boolean>("Time-Paused", Codec.BOOLEAN),
                    (preset, value) -> preset.timePaused = value,
                    (preset) -> preset.timePaused)
            .add()
            .append(new KeyedCodec<Boolean>("Seasonal-Looks", Codec.BOOLEAN),
                    (preset, value) -> preset.seasonalLooks = value,
                    (preset) -> preset.seasonalLooks)
            .add()
            .build();

    @Nullable
    private String name;
    @Nullable
    private String description;
    @Nullable
    private Boolean pvp;
    @Nullable
    private Boolean fallDamage;
    @Nullable
    private Boolean npcSpawning;
    @Nullable
    private Boolean freezeNpcs;
    @Nullable
    private Boolean timePaused;
    @Nullable
    private Boolean seasonalLooks;

    public WorldPreset(){
    }

    public WorldPreset(@Nullable String name, @Nullable String description,
                       @Nullable Boolean pvp, @Nullable Boolean fallDamage,
                       @Nullable Boolean npcSpawning, @Nullable Boolean freezeNpcs,
                       @Nullable Boolean timePaused, @Nullable Boolean seasonalLooks){
        this.name = name;
        this.description = description;
        this.pvp = pvp;
        this.fallDamage = fallDamage;
        this.npcSpawning = npcSpawning;
        this.freezeNpcs = freezeNpcs;
        this.timePaused = timePaused;
        this.seasonalLooks = seasonalLooks;
    }

    /** The presets a fresh config ships with. */
    @Nonnull
    public static WorldPreset[] defaults(){
        return new WorldPreset[]{
                new WorldPreset("PvE", "Players cannot hurt each other; creatures spawn as normal.",
                        false, null, true, false, null, null),
                new WorldPreset("PvP", "Players can fight each other.",
                        true, null, null, null, null, null),
                new WorldPreset("Event", "A calm stage for an event: no PvP, no fall damage, no new creatures, time stands still.",
                        false, false, false, null, true, null),
                new WorldPreset("Maintenance", "Everything holds still while staff work: no PvP, no new creatures, creatures frozen.",
                        false, null, false, true, null, null)
        };
    }

    @Nullable
    public String getName(){
        return name;
    }

    @Nonnull
    public String getDescription(){
        return description == null ? "" : description;
    }

    @Nullable
    public Boolean getPvp(){
        return pvp;
    }

    @Nullable
    public Boolean getFallDamage(){
        return fallDamage;
    }

    @Nullable
    public Boolean getNpcSpawning(){
        return npcSpawning;
    }

    @Nullable
    public Boolean getFreezeNpcs(){
        return freezeNpcs;
    }

    @Nullable
    public Boolean getTimePaused(){
        return timePaused;
    }

    @Nullable
    public Boolean getSeasonalLooks(){
        return seasonalLooks;
    }

    /** @return whether this preset sets anything at all. */
    public boolean isEmpty(){
        return pvp == null && fallDamage == null && npcSpawning == null
                && freezeNpcs == null && timePaused == null && seasonalLooks == null;
    }
}
