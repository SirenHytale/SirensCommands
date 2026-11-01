package plugin.siren.Commands.Staff;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Lists the staff who are online, and marks the ones who are away.
 *
 * <p>The away marker is the point. "Three staff online" is not useful if all
 * three are AFK - a player deciding whether to wait or to file a report needs
 * to know which.</p>
 */
public class StaffCmd extends CommandBase {

    public StaffCmd(){
        super("staff", "server.commands.sirenscommands.staff.desc");

        // No "mods" alias - that name belongs to the mod-list command.
        addAliases("staffonline", "admins");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.staff"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADVENTURER);
    }

    @Override
    protected void executeSync(@Nonnull CommandContext context){
        List<PlayerRef> staff = Staff.online();

        if(staff.isEmpty()){
            context.sendMessage(Text.line("server.commands.sirenscommands.staff.nobody"));
            return;
        }

        staff.sort(Comparator.comparing(PlayerRef::getUsername, String.CASE_INSENSITIVE_ORDER));

        int available = 0;
        for(PlayerRef playerRef : staff){
            UUID uuid = playerRef.getUuid();
            if(uuid == null || !AfkManager.isAfk(uuid)){
                available++;
            }
        }

        context.sendMessage(Message.translation("server.commands.sirenscommands.staff.header")
                .param("count", staff.size())
                .param("available", available)
                .color(Text.CYAN)
                .bold(true));

        for(PlayerRef playerRef : staff){
            UUID uuid = playerRef.getUuid();
            boolean away = uuid != null && AfkManager.isAfk(uuid);

            context.sendMessage(Message.translation(away
                            ? "server.commands.sirenscommands.staff.entryAfk"
                            : "server.commands.sirenscommands.staff.entry")
                    .param("username", playerRef.getUsername())
                    .color(away ? Text.MUTED : Text.ACCENT));
        }
    }
}
