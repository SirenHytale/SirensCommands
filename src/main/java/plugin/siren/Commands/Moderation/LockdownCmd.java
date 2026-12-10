package plugin.siren.Commands.Moderation;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import plugin.siren.SirensCommands;
import plugin.siren.Utils.ChatModeration;
import plugin.siren.Utils.Config.WorldPreset;
import plugin.siren.Utils.WorldPresets;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Refuses new connections from anyone without the bypass permission.
 *
 * <p>Different from {@code /maxplayers 0}, which would also lock out staff and
 * reads to a player as a full server rather than a closed one. Players already
 * online are left alone: a maintenance lock is about stopping new arrivals,
 * and throwing everybody out is {@code /kick}'s job.</p>
 *
 * <p>Persisted, so a restart during maintenance does not quietly reopen the
 * doors.</p>
 *
 * <p>When {@code Lockdown-World-Preset} names a world preset, locking down also
 * applies it to every loaded world (say, the shipped "Maintenance" preset:
 * creatures frozen, nothing new spawning, no PvP), and lifting the lockdown
 * puts back exactly the settings it changed. What each world had before is
 * saved with the moderation data, so the restore still works after a
 * restart; a world that is not loaded when the lockdown is lifted is put back
 * the next time it starts. A world loaded after the lockdown began is left
 * alone. A preset setting staff change by hand during the lockdown is also
 * put back to its pre-lockdown value when it is lifted.</p>
 */
public class LockdownCmd extends CommandBase {

    private static final String LANG = "server.commands.sirenscommands.lockdown.";

    public LockdownCmd(){
        super("lockdown", "server.commands.sirenscommands.lockdown.desc");

        addAliases("maintenance");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.lockdown"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADMIN);
    }

    @Override
    protected void executeSync(@Nonnull CommandContext context){
        boolean locked = ChatModeration.toggleLockdown();

        Message announcement = locked
                ? Message.translation("server.commands.sirenscommands.lockdown.on").color(Text.ERROR)
                : Message.translation("server.commands.sirenscommands.lockdown.off").color(Text.SUCCESS);

        for(PlayerRef playerRef : Universe.get().getPlayers()){
            playerRef.sendMessage(announcement);
        }

        if(!context.isPlayer()){
            context.sendMessage(announcement);
        }

        if(locked){
            applyLockdownPreset(context);
        }else{
            restoreWorlds(context);
        }
    }

    /** Applies the configured lockdown preset to every loaded world, recording what it replaces. */
    private static void applyLockdownPreset(@Nonnull CommandContext context){
        String name = SirensCommands.getConfig().getLockdownWorldPreset();
        if(name.isEmpty()){
            return;
        }
        WorldPreset preset = WorldPresets.find(name);
        if(preset == null || preset.isEmpty()){
            context.sendMessage(Message.translation(LANG + "presetMissing")
                    .param("preset", name)
                    .color(Text.ERROR));
            return;
        }

        ChatModeration.setLockdownPreset(preset.getName());
        int count = 0;
        for(World world : Universe.get().getWorlds().values()){
            if(world == null || !world.isAlive()){
                continue;
            }
            count++;
            WorldPresets.apply(world, preset).whenComplete((before, failure) -> {
                if(failure != null){
                    SirensCommands.LOGGER.atWarning().withCause(failure)
                            .log("Lockdown preset could not be applied to " + world.getName());
                    return;
                }
                // Lifted again before this world caught up: put it straight
                // back rather than leave it in the preset with no record.
                if(before != null && !ChatModeration.recordLockdownBaseline(before)){
                    WorldPresets.restore(before);
                }
            });
        }

        context.sendMessage(Message.translation(LANG + "presetApplied")
                .param("preset", preset.getName())
                .param("count", count)
                .color(Text.MUTED));
        context.sendMessage(WorldPresets.describe(preset));
    }

    /**
     * Puts back what the lockdown preset changed, in every world that is
     * loaded. A world that is not keeps its record and is put back by
     * {@link plugin.siren.Events.StartWorldEventSC} when it next starts.
     */
    private static void restoreWorlds(@Nonnull CommandContext context){
        List<WorldPreset> baseline = ChatModeration.lockdownBaseline();
        if(baseline.isEmpty()){
            return;
        }

        List<CompletableFuture<Boolean>> pending = new ArrayList<>(baseline.size());
        List<String> later = Collections.synchronizedList(new ArrayList<>());
        for(WorldPreset snapshot : baseline){
            // restore() never throws: a world shutting down reads as "not loaded".
            pending.add(WorldPresets.restore(snapshot).handle((restored, failure) -> {
                if(failure != null){
                    SirensCommands.LOGGER.atWarning().withCause(failure)
                            .log("Could not restore world settings for " + snapshot.getName());
                }
                if(failure == null && Boolean.TRUE.equals(restored)){
                    ChatModeration.forgetLockdownBaseline(snapshot);
                    return true;
                }
                later.add(String.valueOf(snapshot.getName()));
                return false;
            }));
        }

        // One summary once every world has answered, not a line per world.
        CompletableFuture.allOf(pending.toArray(CompletableFuture[]::new)).whenComplete((ignored, failure) -> {
            int restored = baseline.size() - later.size();
            context.sendMessage(Message.translation(LANG + "restored")
                    .param("count", restored)
                    .color(Text.MUTED));
            if(!later.isEmpty()){
                List<String> names = new ArrayList<>(later);
                Collections.sort(names);
                SirensCommands.LOGGER.atInfo().log("Lockdown lifted; settings for unloaded worlds "
                        + names + " will be put back when they next start");
                context.sendMessage(Message.translation(LANG + "restoreLater")
                        .param("count", names.size())
                        .param("worlds", String.join(", ", names))
                        .color(Text.MUTED));
            }
        });
    }
}
