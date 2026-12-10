package plugin.siren.Commands.Admin;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.SirensCommands;
import plugin.siren.Utils.UI.RulesPage;

import javax.annotation.Nonnull;

/**
 * Shows the server's rules: as a page with an Accept button for a player, as
 * chat lines for the console (and for a player when no rules are written, so
 * they are told so rather than shown an empty page).
 */
public class RulesCmd extends TextPageCmd {

    public RulesCmd(){
        super("rules", "server.commands.sirenscommands.rules.desc",
                "server.commands.sirenscommands.rules.header",
                "server.commands.sirenscommands.rules.empty",
                () -> SirensCommands.getConfig().getRulesLines());
    }

    @Override
    protected void executeSync(@Nonnull CommandContext context){
        Ref<EntityStore> ref = context.isPlayer() ? context.senderAsPlayerRef() : null;
        if(ref == null || !ref.isValid() || SirensCommands.getConfig().getRulesLines().length == 0){
            super.executeSync(context);
            return;
        }

        // Pages are opened from the player's own world thread.
        World world = ref.getStore().getExternalData().getWorld();
        world.execute(() -> {
            if(!RulesPage.open(ref, false)){
                super.executeSync(context);
            }
        });
    }
}
