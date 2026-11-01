package plugin.siren.Commands.Moderation;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import plugin.siren.Utils.ChatModeration;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.INTEGER;

/**
 * Requires a gap between messages, so a raid cannot flood chat.
 *
 * <p>Bare {@code /slowchat} turns it off - the shortest way to say "stop" is
 * the bare command - and {@code /slowchat <seconds>} is a usage variant with a
 * real positional argument.</p>
 */
public class SlowChatCmd extends CommandBase {

    /** Past this, a lock is the honest tool rather than a very slow chat. */
    private static final int MAX_SECONDS = 300;

    public SlowChatCmd(){
        super("slowchat", "server.commands.sirenscommands.slowchat.desc");

        addAliases("chatslow", "slowmode");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.slowchat"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_SERVER_EDITOR);

        addUsageVariant(new SlowChatSecondsCmd());
    }

    @Override
    protected void executeSync(@Nonnull CommandContext context){
        apply(context, 0);
    }

    /**
     * {@code /slowchat <seconds>}.
     */
    private static class SlowChatSecondsCmd extends CommandBase {

        @Nonnull
        private final RequiredArg<Integer> secondsArg =
                withRequiredArg("seconds", "server.commands.sirenscommands.slowchat.seconds.desc", INTEGER);

        SlowChatSecondsCmd(){
            super("server.commands.sirenscommands.slowchat.desc");
        }

        @Override
        protected void executeSync(@Nonnull CommandContext context){
            apply(context, secondsArg.get(context));
        }
    }

    private static void apply(@Nonnull CommandContext context, int requested){
        int seconds = Math.max(0, Math.min(MAX_SECONDS, requested));

        // Re-stating the current setting is not news - without this guard two
        // staff reacting to the same raid would broadcast the announcement
        // twice.
        if(seconds == ChatModeration.getSlowChatSeconds()){
            context.sendMessage(seconds == 0
                    ? Message.translation("server.commands.sirenscommands.slowchat.off").color(Text.MUTED)
                    : Message.translation("server.commands.sirenscommands.slowchat.on")
                            .param("seconds", seconds)
                            .color(Text.MUTED));
            return;
        }

        ChatModeration.setSlowChatSeconds(seconds);

        Message announcement = seconds == 0
                ? Message.translation("server.commands.sirenscommands.slowchat.off").color(Text.SUCCESS)
                : Message.translation("server.commands.sirenscommands.slowchat.on")
                        .param("seconds", seconds)
                        .color(Text.CYAN);

        for(PlayerRef playerRef : Universe.get().getPlayers()){
            playerRef.sendMessage(announcement);
        }

        if(!context.isPlayer()){
            context.sendMessage(announcement);
        }
    }
}
