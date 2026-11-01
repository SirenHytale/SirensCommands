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
import plugin.siren.Utils.Data.PlayerRecord;
import plugin.siren.Utils.PlayerIndex;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.UUID;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.STRING;

/**
 * Stops a player from speaking in text chat.
 *
 * <p>The top-level {@code /mute} name is free: vanilla's is voice-only and
 * sits at {@code /voice mute}, so this does not shadow it.</p>
 *
 * <p>Takes a name rather than a {@code PLAYER_REF} so somebody can be muted
 * while offline - a moderator reviewing logs after the fact should not have to
 * wait for them to come back.</p>
 */
public class MuteCmd extends CommandBase {

    @Nonnull
    private final RequiredArg<String> playerArg =
            withRequiredArg("player", "server.commands.sirenscommands.mute.player.desc", STRING);

    private final boolean muting;

    private MuteCmd(@Nonnull String name, @Nonnull String description, boolean muting){
        super(name, description);
        this.muting = muting;

        requirePermission(HytalePermissions.fromCommand("sirenscommands.mute"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_SERVER_EDITOR);
    }

    /**
     * @return the {@code /mute} command.
     */
    @Nonnull
    public static MuteCmd mute(){
        MuteCmd command = new MuteCmd("mute", "server.commands.sirenscommands.mute.desc", true);
        command.addAliases("chatmute");
        return command;
    }

    /**
     * @return the {@code /unmute} command.
     */
    @Nonnull
    public static MuteCmd unmute(){
        MuteCmd command = new MuteCmd("unmute", "server.commands.sirenscommands.unmute.desc", false);
        command.addAliases("chatunmute");
        return command;
    }

    @Override
    protected void executeSync(@Nonnull CommandContext context){
        String name = playerArg.get(context);

        PlayerRecord record = PlayerIndex.getByName(name);
        if(record == null || record.getUuid() == null){
            context.sendMessage(Message.translation("server.commands.sirenscommands.lookup.neverSeen")
                    .param("username", name)
                    .color(Text.ERROR));
            return;
        }

        UUID uuid;
        try {
            uuid = UUID.fromString(record.getUuid());
        } catch(IllegalArgumentException e){
            context.sendMessage(Text.error("server.commands.sirenscommands.mute.failed"));
            return;
        }

        String username = String.valueOf(record.getUsername());

        if(!ChatModeration.setMuted(uuid, muting)){
            context.sendMessage(Message.translation(muting
                            ? "server.commands.sirenscommands.mute.already"
                            : "server.commands.sirenscommands.unmute.notMuted")
                    .param("username", username)
                    .color(Text.MUTED));
            return;
        }

        context.sendMessage(Message.translation(muting
                        ? "server.commands.sirenscommands.mute.muted"
                        : "server.commands.sirenscommands.unmute.unmuted")
                .param("username", username)
                .color(Text.SUCCESS));

        // Tell them, if they are here to hear it. A mute nobody notices just
        // reads as the server being broken.
        PlayerRef online = Universe.get().getPlayer(uuid);
        if(online != null){
            online.sendMessage(muting
                    ? Text.error("server.commands.sirenscommands.mute.youAreMuted")
                    : Text.success("server.commands.sirenscommands.unmute.youAreUnmuted"));
        }
    }
}
