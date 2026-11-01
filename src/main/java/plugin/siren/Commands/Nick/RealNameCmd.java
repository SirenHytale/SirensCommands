package plugin.siren.Commands.Nick;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.Universe;
import plugin.siren.Utils.Data.PlayerRecord;
import plugin.siren.Utils.NickManager;
import plugin.siren.Utils.PlayerIndex;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.UUID;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.STRING;

/**
 * Finds out who is behind a nickname.
 *
 * <p>Without this a nickname is a hiding place: you cannot report, ignore or
 * message somebody whose real name you have no way to learn.</p>
 */
public class RealNameCmd extends CommandBase {

    @Nonnull
    private final RequiredArg<String> nickArg =
            withRequiredArg("nickname", "server.commands.sirenscommands.realname.nickname.desc", STRING);

    public RealNameCmd(){
        super("realname", "server.commands.sirenscommands.realname.desc");

        addAliases("whoisnick");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.realname"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_BUILDER);
    }

    @Override
    protected void executeSync(@Nonnull CommandContext context){
        String nickname = NickManager.stripColors(nickArg.get(context));

        UUID uuid = NickManager.resolve(nickname);
        if(uuid == null){
            context.sendMessage(Message.translation("server.commands.sirenscommands.realname.unknown")
                    .param("name", nickname)
                    .color(Text.ERROR));
            return;
        }

        // Prefer the live PlayerRef so the answer is right even if the index
        // has not caught a rename yet; fall back to the index for somebody who
        // nicknamed and then logged off this session.
        var online = Universe.get().getPlayer(uuid);
        String username;
        if(online != null){
            username = online.getUsername();
        } else {
            PlayerRecord record = PlayerIndex.get(uuid);
            username = record != null && record.getUsername() != null ? record.getUsername() : uuid.toString();
        }

        context.sendMessage(Message.translation("server.commands.sirenscommands.realname.result")
                .param("name", nickname)
                .param("username", username)
                .color(Text.CYAN));
    }
}
