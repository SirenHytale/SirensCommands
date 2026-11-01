package plugin.siren.Commands.Info;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import plugin.siren.Utils.Data.PlayerRecord;
import plugin.siren.Utils.PlayerIndex;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Resolves the "which player" question the history commands share: a name if
 * one was given, otherwise the sender.
 */
final class Lookup {

    private Lookup(){
    }

    /**
     * Finds the record the sender is asking about.
     *
     * @param context The command context.
     * @param name    The name asked about, or {@code null} to mean the sender.
     * @return the record, or {@code null} if it could not be resolved - in
     *         which case the sender has already been told why.
     */
    @Nullable
    static PlayerRecord resolve(@Nonnull CommandContext context, @Nullable String name){
        if(name != null){
            PlayerRecord record = PlayerIndex.getByName(name);
            if(record == null){
                context.sendMessage(Message.translation("server.commands.sirenscommands.lookup.neverSeen")
                        .param("username", name)
                        .color(Text.ERROR));
                return null;
            }
            return record;
        }

        if(!context.isPlayer()){
            context.sendMessage(Text.error("server.commands.sirenscommands.lookup.consoleNeedsName"));
            return null;
        }

        PlayerRef sender = context.senderAs(PlayerRef.class);
        if(sender.getUuid() == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.lookup.failed"));
            return null;
        }

        PlayerRecord record = PlayerIndex.get(sender.getUuid());
        if(record == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.lookup.failed"));
            return null;
        }
        return record;
    }
}
