package plugin.siren.Commands.Nick;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.ECS.Components.SirenPlayerComponent;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.NickManager;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.STRING;

/**
 * Changes the name you appear under.
 *
 * <p>Writes a {@link com.hypixel.hytale.server.core.modules.entity.component.DisplayNameComponent},
 * which vanilla {@code /who} already reads - so a nickname shows up there
 * without this mod doing anything further.</p>
 *
 * <p>Color codes ({@code &a}, {@code &c}, and so on) need a separate permission, so an
 * owner can allow nicknames generally while keeping the rainbow behind a
 * rank.</p>
 */
public class NickCmd extends AbstractPlayerCommand {

    /** The permission needed to use {@code &x} color codes in a nickname. */
    public static final String COLOR_PERMISSION = "sirenscommands.nick.color";

    /** Names that would collide with a {@code /nick} sub-command. */
    private static final Set<String> RESERVED_NAMES = Set.of("reset", "off", "clear");

    @Nonnull
    private final RequiredArg<String> nameArg =
            withRequiredArg("name", "server.commands.sirenscommands.nick.name.desc", STRING);

    public NickCmd(){
        super("nick", "server.commands.sirenscommands.nick.desc");

        addAliases("nickname");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.nick"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_BUILDER);

        addSubCommand(new NickResetCmd());
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        UUID uuid = playerRef.getUuid();
        if(uuid == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.nick.failed"));
            return;
        }

        AfkManager.markActive(uuid);

        String raw = nameArg.get(context);

        if(NickManager.hasColors(raw) && !playerRef.hasPermission(COLOR_PERMISSION)){
            context.sendMessage(Text.error("server.commands.sirenscommands.nick.noColor"));
            return;
        }

        String plain = NickManager.stripColors(raw);

        // The RAW form is bounded too: the visible part is capped below, but
        // the chat formatter re-renders the codes on every line the player
        // speaks, so the code-carrying form must not be unbounded either.
        if(!NickManager.isValid(plain) || raw.length() > NickManager.MAX_RAW_LENGTH){
            context.sendMessage(Message.translation("server.commands.sirenscommands.nick.badName")
                    .param("min", NickManager.MIN_LENGTH)
                    .param("max", NickManager.MAX_LENGTH)
                    .color(Text.ERROR));
            return;
        }

        // "reset", "off" and "clear" are sub-commands of /nick - a nickname
        // spelled like one could be set but never removed by its owner, since
        // the tree would match the sub-command first. Same rule /sethome
        // applies to "list" and "delete".
        if(RESERVED_NAMES.contains(plain.toLowerCase(Locale.ROOT))){
            context.sendMessage(Message.translation("server.commands.sirenscommands.nick.reserved")
                    .param("name", plain)
                    .color(Text.ERROR));
            return;
        }

        // Two players answering to one name would make /msg ambiguous and
        // /realname useless.
        if(NickManager.isTaken(plain, uuid)){
            context.sendMessage(Message.translation("server.commands.sirenscommands.nick.taken")
                    .param("name", plain)
                    .color(Text.ERROR));
            return;
        }

        SirenPlayerComponent siren = store.ensureAndGetComponent(ref, SirenPlayerComponent.getComponentType());
        if(siren == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.nick.failed"));
            return;
        }

        siren.setNickname(raw);
        NickManager.cache(uuid, raw);
        NickManager.applyDisplayName(store, ref, raw);

        context.sendMessage(Message.translation("server.commands.sirenscommands.nick.set")
                .param("name", NickManager.render(raw, Text.ACCENT))
                .color(Text.SUCCESS));
    }

    /**
     * {@code /nick reset}.
     */
    private static class NickResetCmd extends AbstractPlayerCommand {

        NickResetCmd(){
            super("reset", "server.commands.sirenscommands.nick.reset.desc");
            addAliases("off", "clear");
        }

        @Override
        protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                               @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
            UUID uuid = playerRef.getUuid();
            if(uuid == null){
                context.sendMessage(Text.error("server.commands.sirenscommands.nick.failed"));
                return;
            }

            AfkManager.markActive(uuid);

            SirenPlayerComponent siren = store.ensureAndGetComponent(ref, SirenPlayerComponent.getComponentType());
            if(siren == null){
                context.sendMessage(Text.error("server.commands.sirenscommands.nick.failed"));
                return;
            }

            if(siren.getNickname() == null){
                context.sendMessage(Text.line("server.commands.sirenscommands.nick.none"));
                return;
            }

            siren.setNickname(null);
            NickManager.cache(uuid, null);
            NickManager.applyDisplayName(store, ref, null);

            context.sendMessage(Message.translation("server.commands.sirenscommands.nick.cleared")
                    .param("username", playerRef.getUsername())
                    .color(Text.SUCCESS));
        }
    }
}
