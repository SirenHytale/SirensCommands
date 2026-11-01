package plugin.siren.Commands.Admin;

import plugin.siren.SirensCommands;

/**
 * Shows the server's rules.
 */
public class RulesCmd extends TextPageCmd {

    public RulesCmd(){
        super("rules", "server.commands.sirenscommands.rules.desc",
                "server.commands.sirenscommands.rules.header",
                "server.commands.sirenscommands.rules.empty",
                () -> SirensCommands.getConfig().getRulesLines());
    }
}
