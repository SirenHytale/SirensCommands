package plugin.siren.Commands.Admin;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.function.Supplier;

/**
 * The shared body of {@code /motd} and {@code /rules}: print a configured block
 * of text, or say plainly that the owner has not written one.
 *
 * <p>The empty case matters more than it looks. A server that ships with an
 * empty rules list should tell a player asking for the rules that there are
 * none written down, not print a bare header and leave them wondering whether
 * the command is broken.</p>
 */
abstract class TextPageCmd extends CommandBase {

    @Nonnull
    private final Supplier<String[]> lines;
    @Nonnull
    private final String headerKey;
    @Nonnull
    private final String emptyKey;

    /**
     * @param name        The command name.
     * @param description Its translation key.
     * @param headerKey   The header line's translation key.
     * @param emptyKey    What to say when nothing is configured.
     * @param lines       Reads the configured lines. A supplier so a config
     *                    reload is picked up without re-registering.
     */
    TextPageCmd(@Nonnull String name, @Nonnull String description,
                @Nonnull String headerKey, @Nonnull String emptyKey,
                @Nonnull Supplier<String[]> lines){
        super(name, description);
        this.headerKey = headerKey;
        this.emptyKey = emptyKey;
        this.lines = lines;

        requirePermission(HytalePermissions.fromCommand("sirenscommands." + name));
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADVENTURER);
    }

    @Override
    protected void executeSync(@Nonnull CommandContext context){
        String[] body = lines.get();

        if(body.length == 0){
            context.sendMessage(Text.line(emptyKey));
            return;
        }

        context.sendMessage(Text.header(headerKey));
        for(String line : body){
            context.sendMessage(Message.raw(line).color(Text.ACCENT));
        }
    }
}
