package plugin.siren.Commands.Info;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.plugin.PluginBase;
import com.hypixel.hytale.server.core.plugin.PluginManager;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Lists the mods loaded on this server, with their versions.
 *
 * <p>Vanilla {@code /plugin list} prints bare identifiers with no version and
 * no state, which is exactly the information a player reporting a bug needs.
 * Registered as {@code /mods} because {@code /plugins} and {@code /pl} are
 * already vanilla aliases for the built-in command.</p>
 */
public class ModsCmd extends CommandBase {

    public ModsCmd(){
        super("mods", "server.commands.sirenscommands.mods.desc");

        addAliases("modlist");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.mods"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADVENTURER);
    }

    @Override
    protected void executeSync(@Nonnull CommandContext context){
        List<PluginBase> plugins = new ArrayList<>(PluginManager.get().getPlugins());
        plugins.sort(Comparator.comparing(PluginBase::getName, String.CASE_INSENSITIVE_ORDER));

        context.sendMessage(Message.translation("server.commands.sirenscommands.mods.header")
                .param("count", plugins.size())
                .color(Text.CYAN)
                .bold(true));

        for(PluginBase plugin : plugins){
            var manifest = plugin.getManifest();
            context.sendMessage(Message.translation("server.commands.sirenscommands.mods.entry")
                    .param("name", plugin.getName())
                    .param("version", manifest.getVersion().toString())
                    .param("state", plugin.getState().name())
                    .color(Text.ACCENT));
        }
    }
}
