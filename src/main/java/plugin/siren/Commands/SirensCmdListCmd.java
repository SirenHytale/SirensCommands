package plugin.siren.Commands;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import plugin.siren.SirensCommands;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.Locale;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.STRING;

/**
 * The mod's own index: every command it adds, grouped by what it is for.
 *
 * <p>Grew from six lines to forty across this release, which is past what a
 * chat window holds - so it takes a section name and shows one group at a
 * time, with a bare {@code /scmds} listing the sections.</p>
 *
 * <p>Sections are a plain positional word rather than a flag, matching the rest
 * of the mod.</p>
 */
public class SirensCmdListCmd extends CommandBase {

    /**
     * One group of commands, as it appears in the listing.
     *
     * @param key     The section name a player types.
     * @param titleKey Its header translation key.
     * @param entries  The command lines, already translation keys.
     */
    private record Section(String key, String titleKey, String[] entries) {
    }

    private static final Section[] SECTIONS = {
            new Section("messaging", "server.commands.sirenscommands.list.messaging", new String[]{
                    "/msg, /tell, /w <player> <message> : Send a private message",
                    "/reply, /r <message> : Reply to the last person who messaged you",
                    "/mail send <player> <message> : Write to someone who is offline",
                    "/mail, /mail read : Read your letters",
                    "/mail clear : Throw your letters away",
                    "/msgtoggle : Refuse or allow private messages",
                    "/ignore <player>, /unignore <player> : Block one person",
                    "/ignorelist : See who you are ignoring",
                    "/socialspy : Watch every private message (staff)"
            }),
            new Section("teleport", "server.commands.sirenscommands.list.teleport", new String[]{
                    "/tpa <player> : Ask to teleport to a player",
                    "/tpahere <player> : Ask a player to come to you",
                    "/tpaccept, /tpdeny : Answer a request waiting on you",
                    "/tpcancel : Withdraw your request or stop a warmup",
                    "/rtp, /wild : Teleport somewhere random and safe",
                    "/back : Return to where you last died (staff)",
                    "/jump : Teleport to the block you are looking at (staff)",
                    "/thru : Step through the wall in front of you (staff)",
                    "/tpall : Pull every player to you (staff)",
                    "/tphere <player> : Pull one player to you (staff)",
                    "/tpworld <world> : Travel to another world's spawn (staff)"
            }),
            new Section("homes", "server.commands.sirenscommands.list.homes", new String[]{
                    "/sethome <name> : Save where you are standing (staff)",
                    "/home <name> : Travel to a home (staff)",
                    "/home list, /homes : See the homes you have (staff)",
                    "/home delete <name>, /delhome <name> : Get rid of one (staff)"
            }),
            new Section("players", "server.commands.sirenscommands.list.players", new String[]{
                    "/list, /players : See who is connected",
                    "/near <radius> : See who is close by",
                    "/afk <reason> : Mark yourself away",
                    "/playtime <player> : How long they have played",
                    "/seen <player> : When they were last online",
                    "/firstjoin <player> : When they first joined",
                    "/whois <player> : Everything about a player at once",
                    "/nick <name>, /nick reset : Change the name you appear under (staff)",
                    "/realname <nickname> : Find out who is behind a nickname (staff)",
                    "/staff : See which staff are online",
                    "/mods : What is loaded on this server",
                    "/season : Which festive looks are showing, and until when"
            }),
            new Section("server", "server.commands.sirenscommands.list.server", new String[]{
                    "/motd : The message of the day",
                    "/rules : The server rules, with an Accept button",
                    "/kit <name>, /kit list : Claim a kit (staff)",
                    "/helpop <message> : Ask staff for help",
                    "/report <player> <reason> : Report a player",
                    "/broadcast, /bc <message> : Announce to everyone (staff)",
                    "/bctitle <title> | <subtitle> : Announce across everyone's screen (staff)",
                    "/mute, /unmute <player> : Silence one player (staff)",
                    "/mutechat : Lock chat for everyone (staff)",
                    "/slowchat <seconds> : Require a gap between messages (staff)",
                    "/lockdown, /maintenance : Refuse new connections (admin)",
                    "/worldpreset <preset> <world> : Apply a set of world settings (admin)",
                    "/season on, /season off : Festive looks in this world (admin)"
            }),
            new Section("world", "server.commands.sirenscommands.list.world", new String[]{
                    "/day, /night : Set the time of day",
                    "/dawn, /midday, /dusk, /midnight : Set a precise time",
                    "/sun, /rain, /storm : Set the weather (staff)",
                    "/top : Go to the surface",
                    "/gmc, /gma : Change gamemode",
                    "/trash : Open a disposal container (staff)",
                    "/condense, /sortinv : Tidy your storage (staff)",
                    "/heal <player> : Restore health, stamina, mana and oxygen (staff)",
                    "/repair, /repair all : Restore item durability (staff)",
                    "/god <player> : Toggle invulnerability (staff)",
                    "/clearinv, /ci <player> : Empty an inventory (staff)",
                    "/suicide, /die : Kill yourself"
            })
    };

    public SirensCmdListCmd(){
        super("sirenscommands", "server.commands.sirenscommands.list");

        addAliases("sirenscmds", "sirencommands", "sirencmds", "scmds", "scmd");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.list"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_NONE);

        addUsageVariant(new SectionCmd());
    }

    @Override
    protected void executeSync(@Nonnull CommandContext context){
        header(context);
        showIndex(context);
    }

    /**
     * {@code /scmds <section>}.
     */
    private static class SectionCmd extends CommandBase {

        @Nonnull
        private final RequiredArg<String> sectionArg =
                withRequiredArg("section", "server.commands.sirenscommands.list.section.desc", STRING);

        SectionCmd(){
            super("server.commands.sirenscommands.list.section.desc");
        }

        @Override
        protected void executeSync(@Nonnull CommandContext context){
            header(context);

            String requested = sectionArg.get(context).toLowerCase(Locale.ROOT);

            for(Section section : SECTIONS){
                if(section.key().equals(requested)){
                    show(context, section);
                    return;
                }
            }

            context.sendMessage(Message.translation("server.commands.sirenscommands.list.unknownSection")
                    .param("section", requested)
                    .color(Text.ERROR));
            showIndex(context);
        }
    }

    private static void header(@Nonnull CommandContext context){
        context.sendMessage(Message.raw("Siren's Commands").color(Text.CYAN).bold(true));
        context.sendMessage(Message.translation("server.commands.sirenscommands.list.version")
                .param("version", SirensCommands.getVersion())
                .color(Text.MUTED)
                .italic(true));
    }

    /**
     * Lists the sections, with a reminder of how to open one.
     */
    private static void showIndex(@Nonnull CommandContext context){
        context.sendMessage(Text.line("server.commands.sirenscommands.list.indexHeader"));

        for(Section section : SECTIONS){
            context.sendMessage(Message.translation(section.titleKey())
                    .param("section", section.key())
                    .param("count", section.entries().length)
                    .color(Text.ACCENT));
        }

        context.sendMessage(Text.line("server.commands.sirenscommands.list.indexHint"));
    }

    /**
     * Prints one section's commands.
     *
     * <p>Lines are raw rather than translated: they are a listing of command
     * syntax, and translating {@code /sethome <name>} would mean translating
     * the command names themselves, which the parser would then not accept.</p>
     */
    private static void show(@Nonnull CommandContext context, @Nonnull Section section){
        context.sendMessage(Message.translation(section.titleKey())
                .param("section", section.key())
                .param("count", section.entries().length)
                .color(Text.CYAN)
                .bold(true));

        for(String entry : section.entries()){
            context.sendMessage(Message.raw(entry).color(Text.ACCENT));
        }
    }
}
