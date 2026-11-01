package plugin.siren.Commands.Admin;

import plugin.siren.SirensCommands;

/**
 * Shows the server's message of the day.
 *
 * <p>The same lines players are shown when they join, so somebody who scrolled
 * past it on login can get it back.</p>
 */
public class MotdCmd extends TextPageCmd {

    public MotdCmd(){
        super("motd", "server.commands.sirenscommands.motd.desc",
                "server.commands.sirenscommands.motd.header",
                "server.commands.sirenscommands.motd.empty",
                () -> SirensCommands.getConfig().getMotdLines());

        addAliases("messageoftheday");
    }
}
