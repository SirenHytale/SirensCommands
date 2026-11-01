package plugin.siren.Commands.Mail;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.Data.MailMessage;
import plugin.siren.Utils.Data.PlayerRecord;
import plugin.siren.Utils.MailManager;
import plugin.siren.Utils.MessageManager;
import plugin.siren.Utils.PlayerIndex;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.UUID;

import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.GREEDY_STRING;
import static com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes.STRING;

/**
 * Leaves a message for a player who is not online.
 *
 * <p>The completion of {@code /msg}, which simply fails when its target has
 * logged off. Recipients are resolved by name against the player index rather
 * than against online players, so anyone who has ever played here can be
 * written to.</p>
 *
 * <p>{@code /mail} on its own reads, which is what somebody who was just told
 * they have mail is trying to do.</p>
 */
public class MailCmd extends AbstractPlayerCommand {

    /** Long enough for a real note, short enough to stay one chat line. */
    private static final int MAX_BODY_LENGTH = 256;

    public MailCmd(){
        super("mail", "server.commands.sirenscommands.mail.desc");

        addAliases("inbox");

        requirePermission(HytalePermissions.fromCommand("sirenscommands.mail"));
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADVENTURER);

        addSubCommand(new MailSendCmd());
        addSubCommand(new MailReadCmd());
        addSubCommand(new MailClearCmd());
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
        read(context, playerRef);
    }

    /**
     * Prints a player's mailbox and marks it read.
     */
    private static void read(@Nonnull CommandContext context, @Nonnull PlayerRef playerRef){
        UUID uuid = playerRef.getUuid();
        if(uuid == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.mail.failed"));
            return;
        }

        AfkManager.markActive(uuid);

        List<MailMessage> box = MailManager.get(uuid);
        if(box.isEmpty()){
            context.sendMessage(Text.line("server.commands.sirenscommands.mail.empty"));
            return;
        }

        context.sendMessage(Message.translation("server.commands.sirenscommands.mail.header")
                .param("count", box.size())
                .color(Text.CYAN)
                .bold(true));

        for(MailMessage mail : box){
            context.sendMessage(Message.translation(mail.isRead()
                            ? "server.commands.sirenscommands.mail.entry"
                            : "server.commands.sirenscommands.mail.entryUnread")
                    .param("username", String.valueOf(mail.getFromName()))
                    .param("ago", Text.ago(mail.getSent()))
                    .param("message", String.valueOf(mail.getBody()))
                    .color(mail.isRead() ? Text.MUTED : Text.WHISPER));
        }

        // Marked read only once they have actually been shown, so a failure
        // above leaves them still flagged as new.
        MailManager.markAllRead(uuid);

        context.sendMessage(Text.line("server.commands.sirenscommands.mail.clearHint"));
    }

    /**
     * {@code /mail send <player> <message>}.
     */
    private static class MailSendCmd extends AbstractPlayerCommand {

        @Nonnull
        private final RequiredArg<String> playerArg =
                withRequiredArg("player", "server.commands.sirenscommands.mail.player.desc", STRING);

        @Nonnull
        private final RequiredArg<String> messageArg =
                withRequiredArg("message", "server.commands.sirenscommands.mail.message.desc", GREEDY_STRING);

        MailSendCmd(){
            super("send", "server.commands.sirenscommands.mail.send.desc");
            addAliases("write");
        }

        @Override
        protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                               @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
            UUID senderUuid = playerRef.getUuid();
            if(senderUuid == null){
                context.sendMessage(Text.error("server.commands.sirenscommands.mail.failed"));
                return;
            }

            AfkManager.markActive(senderUuid);

            String name = playerArg.get(context);
            PlayerRecord record = PlayerIndex.getByName(name);
            if(record == null || record.getUuid() == null){
                context.sendMessage(Message.translation("server.commands.sirenscommands.lookup.neverSeen")
                        .param("username", name)
                        .color(Text.ERROR));
                return;
            }

            UUID targetUuid;
            try {
                targetUuid = UUID.fromString(record.getUuid());
            } catch(IllegalArgumentException e){
                context.sendMessage(Text.error("server.commands.sirenscommands.mail.failed"));
                return;
            }

            if(targetUuid.equals(senderUuid)){
                context.sendMessage(Text.error("server.commands.sirenscommands.mail.self"));
                return;
            }

            // The same two refusals /msg honors. Mail that walked around an
            // ignore would make the ignore worthless.
            if(!MessageManager.acceptsMessages(targetUuid)
                    && !playerRef.hasPermission("sirenscommands.msg.bypass")){
                context.sendMessage(Message.translation("server.commands.sirenscommands.msg.refused")
                        .param("username", String.valueOf(record.getUsername()))
                        .color(Text.ERROR));
                return;
            }

            if(MessageManager.isIgnoring(targetUuid, senderUuid)
                    && !playerRef.hasPermission("sirenscommands.msg.bypass")){
                // Deliberately the same wording as a full mailbox rather than
                // "they ignored you" - an ignore the sender can confirm is an
                // ignore they will work around.
                context.sendMessage(Message.translation("server.commands.sirenscommands.mail.undeliverable")
                        .param("username", String.valueOf(record.getUsername()))
                        .color(Text.ERROR));
                return;
            }

            String body = messageArg.get(context).strip();
            if(body.isEmpty()){
                context.sendMessage(Text.error("server.commands.sirenscommands.mail.emptyBody"));
                return;
            }
            if(body.length() > MAX_BODY_LENGTH){
                body = body.substring(0, MAX_BODY_LENGTH);
            }

            if(!MailManager.send(targetUuid, playerRef.getUsername(), senderUuid, body)){
                context.sendMessage(Message.translation("server.commands.sirenscommands.mail.undeliverable")
                        .param("username", String.valueOf(record.getUsername()))
                        .color(Text.ERROR));
                return;
            }

            context.sendMessage(Message.translation("server.commands.sirenscommands.mail.sent")
                    .param("username", String.valueOf(record.getUsername()))
                    .color(Text.SUCCESS));

            // If they happen to be online, tell them now rather than making
            // them relog to hear about it.
            PlayerRef online = Universe.get().getPlayer(targetUuid);
            if(online != null){
                online.sendMessage(Message.translation("server.commands.sirenscommands.mail.arrived")
                        .param("username", playerRef.getUsername())
                        .color(Text.WHISPER));
            }
        }
    }

    /**
     * {@code /mail read}.
     */
    private static class MailReadCmd extends AbstractPlayerCommand {

        MailReadCmd(){
            super("read", "server.commands.sirenscommands.mail.read.desc");
            addAliases("list", "ls");
        }

        @Override
        protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                               @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
            read(context, playerRef);
        }
    }

    /**
     * {@code /mail clear}.
     */
    private static class MailClearCmd extends AbstractPlayerCommand {

        MailClearCmd(){
            super("clear", "server.commands.sirenscommands.mail.clear.desc");
            addAliases("delete");
        }

        @Override
        protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                               @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world){
            UUID uuid = playerRef.getUuid();
            if(uuid == null){
                context.sendMessage(Text.error("server.commands.sirenscommands.mail.failed"));
                return;
            }

            AfkManager.markActive(uuid);

            int cleared = MailManager.clear(uuid);
            context.sendMessage(cleared == 0
                    ? Text.line("server.commands.sirenscommands.mail.empty")
                    : Message.translation("server.commands.sirenscommands.mail.cleared")
                            .param("count", cleared)
                            .color(Text.SUCCESS));
        }
    }
}
