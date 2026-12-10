package plugin.siren.Commands.Admin;

import com.hypixel.hytale.protocol.packets.interface_.EventTitleStyle;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.util.EventTitleUtil;
import plugin.siren.SirensCommands;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.GREEDY_STRING;

/**
 * {@code /bctitle <title> | <subtitle>}: an announcement across the middle of
 * every player's screen, the banner vanilla uses for zone names.
 *
 * <p>A {@code |} splits the text into a big title and a smaller line under it;
 * without one the whole text is the title. How long it stays up, and whether
 * it uses the larger "major" banner, are config settings rather than flags.
 * By default the same words also go to chat, prefixed like {@code /broadcast},
 * because a title fades and a player who looked away should still be able to
 * read it.</p>
 *
 * <p>Built on {@code EventTitleUtil} (Server 0.8.0-pre.8), not on the new
 * server-side UI HUD widgets: the engine marks those "not yet ready for
 * production use", and their views ship inside the client.</p>
 */
public class BroadcastTitleCmd extends CommandBase {

    private static final String LANG = "server.commands.sirenscommands.bctitle.";

    /** Seconds the banner takes to fade in and out. */
    private static final float FADE_SECONDS = 1.0f;

    @Nonnull
    private final RequiredArg<String> messageArg =
            withRequiredArg("message", "server.commands.sirenscommands.bctitle.message.desc", GREEDY_STRING);

    public BroadcastTitleCmd(){
        super("bctitle", "server.commands.sirenscommands.bctitle.desc");

        addAliases("broadcasttitle", "titlebc", "screenbc");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.bctitle"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_SERVER_EDITOR);
    }

    @Override
    protected void executeSync(@Nonnull CommandContext context){
        String raw = messageArg.get(context).strip();

        String title = raw;
        String subtitle = "";
        int bar = raw.indexOf('|');
        if(bar >= 0){
            title = raw.substring(0, bar).strip();
            subtitle = raw.substring(bar + 1).strip();
        }

        if(title.isEmpty()){
            context.sendMessage(Text.error(LANG + "empty"));
            return;
        }

        var config = SirensCommands.getConfig();
        Message primary = Message.raw(title);
        Message secondary = subtitle.isEmpty() ? null : Message.raw(subtitle);
        EventTitleStyle style = config.isBroadcastTitleMajor() ? EventTitleStyle.Major : EventTitleStyle.Default;

        int shown = 0;
        for(PlayerRef playerRef : Universe.get().getPlayers()){
            // Still joining (not in a world yet): its client is not ready for
            // HUD packets. It gets the chat copy below instead.
            if(playerRef.getReference() == null){
                continue;
            }
            // A null subtitle would be dereferenced inside the packet builder
            // (EventTitleUtil reads getFormattedMessage() off both), so an
            // absent one is sent as an empty message.
            EventTitleUtil.showEventTitleToPlayer(playerRef, primary,
                    secondary == null ? Message.empty() : secondary, style, null,
                    config.getBroadcastTitleSeconds(), FADE_SECONDS, FADE_SECONDS);
            shown++;
        }

        if(config.isBroadcastTitleChatCopy()){
            Message line = Message.empty();
            String prefix = config.getBroadcastPrefix();
            if(!prefix.isEmpty()){
                line.insert(Message.raw(prefix + " ").color(Text.CYAN).bold(true));
            }
            line.insert(Message.raw(title).color(Text.ACCENT).bold(true));
            if(!subtitle.isEmpty()){
                line.insert(Message.raw(" - " + subtitle).color(Text.ACCENT));
            }
            for(PlayerRef playerRef : Universe.get().getPlayers()){
                playerRef.sendMessage(line);
            }
        }

        // The sender always hears back: the console is not in getPlayers(),
        // and a staff member with no one else online would otherwise see a
        // title and wonder whether anyone else did.
        context.sendMessage(Message.translation(LANG + "sent")
                .param("count", shown)
                .color(Text.MUTED));
    }
}
