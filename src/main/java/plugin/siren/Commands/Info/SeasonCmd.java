package plugin.siren.Commands.Info;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.type.model.config.condition.SeasonalCondition;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.SirensCommands;
import plugin.siren.Utils.Config.WorldPreset;
import plugin.siren.Utils.Seasons;
import plugin.siren.Utils.Text;
import plugin.siren.Utils.WorldPresets;

import javax.annotation.Nonnull;
import java.time.MonthDay;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.STRING;

/**
 * {@code /season}: which festive looks are showing today, until when, and what
 * comes next. {@code /season <on|off>} switches festive looks for the world the
 * admin is standing in.
 *
 * <p>Update 8 dresses some models up between two calendar days (see
 * {@link Seasons}). Nothing in vanilla tells a player that is happening or for
 * how long; this does.</p>
 */
public class SeasonCmd extends AbstractPlayerCommand {

    private static final String LANG = "server.commands.sirenscommands.season.";
    private static final DateTimeFormatter LABEL = DateTimeFormatter.ofPattern("MMM d", Locale.US);

    public SeasonCmd(){
        super("season", "server.commands.sirenscommands.season.desc");

        addAliases("seasons", "festive");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.season"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADVENTURER);

        addUsageVariant(new SeasonToggleCmd());
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        List<Seasons.Window> windows = Seasons.windows();

        context.sendMessage(Text.header(LANG + "header"));

        if(windows.isEmpty()){
            context.sendMessage(Text.line(LANG + "none"));
            return;
        }

        MonthDay override = SeasonalCondition.getTodayOverride();
        if(override != null){
            context.sendMessage(Message.translation(LANG + "override")
                    .param("date", LABEL.format(override.atYear(2000)))
                    .color(Text.MUTED));
        }

        if(!world.getWorldConfig().isSeasonalModelAttachmentsEnabled()){
            context.sendMessage(Message.translation(LANG + "worldOff")
                    .param("world", world.getName())
                    .color(Text.MUTED));
        }

        boolean anyActive = false;
        for(Seasons.Window window : windows){
            if(!window.isActive()){
                continue;
            }
            anyActive = true;
            context.sendMessage(Message.translation(LANG + "active")
                    .param("models", window.modelSummary())
                    .param("end", window.endLabel())
                    .color(Text.SUCCESS));
        }
        if(!anyActive){
            context.sendMessage(Text.line(LANG + "quiet"));
        }

        Seasons.Window next = Seasons.next(windows);
        if(next != null){
            long days = next.daysUntilStart();
            context.sendMessage(Message.translation(days == 1 ? LANG + "nextOne" : LANG + "next")
                    .param("models", next.modelSummary())
                    .param("start", next.startLabel())
                    .param("end", next.endLabel())
                    .param("days", days)
                    .color(Text.ACCENT));
        }
    }

    /**
     * The one festive line a joining player is shown, or {@code null} when
     * there is nothing festive on in their world.
     */
    public static Message joinLine(@Nonnull World world){
        if(!world.getWorldConfig().isSeasonalModelAttachmentsEnabled()){
            return null;
        }
        List<Seasons.Window> active = Seasons.active();
        if(active.isEmpty()){
            return null;
        }
        Seasons.Window first = active.get(0);
        // Composed as children of an empty message, like /broadcast: the
        // festive line and the "+N more" note carry different colors.
        Message line = Message.empty();
        line.insert(Message.translation(LANG + "join")
                .param("models", first.modelSummary())
                .param("end", first.endLabel())
                .color(Text.SUCCESS));
        if(active.size() > 1){
            line.insert(Message.raw(" "));
            line.insert(Message.translation(LANG + "joinMore")
                    .param("count", active.size() - 1)
                    .color(Text.MUTED));
        }
        return line;
    }

    /**
     * {@code /season <on|off>}: festive looks on or off in the admin's
     * current world. Saved with the world, like vanilla's world settings.
     */
    private static class SeasonToggleCmd extends AbstractPlayerCommand {

        @Nonnull
        private final RequiredArg<String> stateArg =
                withRequiredArg("state", "server.commands.sirenscommands.season.state.desc", STRING);

        SeasonToggleCmd(){
            super("server.commands.sirenscommands.season.toggle.desc");

            // Its own node, so /season stays open to everyone while switching
            // looks does not. Not added to a group: the engine only pushes
            // groups down to subcommands, not usage variants, so only Admin
            // (which holds *) has it until an owner grants it.
            requirePermission(HytalePermissions.fromCommand("sirenscommands.season.toggle"));
        }

        @Override
        protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                               @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
            Boolean on = parseState(stateArg.get(context));
            if(on == null){
                context.sendMessage(Text.error(LANG + "badState"));
                return;
            }

            // Same path a world preset takes: written on the world thread,
            // saved with the world, looks refreshed at once.
            WorldPresets.apply(world, new WorldPreset(world.getName(), null,
                    null, null, null, null, null, on)).whenComplete((before, failure) -> {
                if(failure != null || before == null){
                    if(failure != null){
                        SirensCommands.LOGGER.atWarning().withCause(failure)
                                .log("Could not switch festive looks in " + world.getName());
                    }
                    context.sendMessage(Message.translation(LANG + "failed")
                            .param("world", world.getName())
                            .color(Text.ERROR));
                    return;
                }
                context.sendMessage(Message.translation(on ? LANG + "turnedOn" : LANG + "turnedOff")
                        .param("world", world.getName())
                        .color(Text.SUCCESS));
            });
        }
    }

    /** "on"/"off" and the obvious synonyms, or {@code null}. */
    static Boolean parseState(@Nonnull String raw){
        return switch(raw.strip().toLowerCase(Locale.ROOT)){
            case "on", "true", "yes", "enable", "enabled" -> Boolean.TRUE;
            case "off", "false", "no", "disable", "disabled" -> Boolean.FALSE;
            default -> null;
        };
    }
}
