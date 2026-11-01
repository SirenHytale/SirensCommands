package plugin.siren.Commands.Home;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.ECS.Components.SirenPlayerComponent;
import plugin.siren.Utils.AfkManager;
import plugin.siren.Utils.Home;
import plugin.siren.Utils.HomeManager;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.Locale;
import java.util.Map;

/**
 * The three things every home command does, in one place so {@code /home list}
 * and {@code /homes} - and {@code /home delete} and {@code /delhome} - cannot
 * behave differently from each other.
 */
final class Homes {

    private Homes(){
    }

    /**
     * Travels to one of the player's homes.
     *
     * @param context The command context.
     * @param store   The player's entity store.
     * @param ref     The player's entity reference.
     * @param player  The player.
     * @param world   The world they are in.
     * @param name    The home to travel to.
     */
    static void travel(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                       @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef player,
                       @Nonnull World world, @Nonnull String name){
        markActive(player);

        Map<String, Home> homes = read(context, store, ref);
        if(homes == null){
            return;
        }

        Home home = homes.get(name.toLowerCase(Locale.ROOT));
        if(home == null){
            context.sendMessage(Message.translation(homes.isEmpty()
                            ? "server.commands.sirenscommands.home.noneAtAll"
                            : "server.commands.sirenscommands.home.unknown")
                    .param("name", name)
                    .color(Text.ERROR));
            return;
        }

        if(!HomeManager.travelTo(ref, world, home)){
            context.sendMessage(Message.translation("server.commands.sirenscommands.home.worldGone")
                    .param("name", home.getName())
                    .param("world", home.getWorldName())
                    .color(Text.ERROR));
            return;
        }

        context.sendMessage(Message.translation("server.commands.sirenscommands.home.travelled")
                .param("name", home.getName())
                .color(Text.SUCCESS));
    }

    /**
     * Lists the player's homes, with how many of their allowance are used.
     */
    static void list(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                     @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef player){
        markActive(player);

        Map<String, Home> homes = read(context, store, ref);
        if(homes == null){
            return;
        }

        int limit = HomeManager.getHomeLimit(player);

        if(homes.isEmpty()){
            context.sendMessage(Text.line("server.commands.sirenscommands.home.noneAtAll"));
            context.sendMessage(Message.translation("server.commands.sirenscommands.home.listHint")
                    .param("limit", limit)
                    .color(Text.MUTED));
            return;
        }

        context.sendMessage(Message.translation("server.commands.sirenscommands.home.listHeader")
                .param("used", homes.size())
                .param("limit", limit)
                .color(Text.CYAN)
                .bold(true));

        for(Home home : homes.values()){
            context.sendMessage(Message.translation("server.commands.sirenscommands.home.listEntry")
                    .param("name", home.getName())
                    .param("world", home.getWorldName())
                    .param("position", Text.position(home.getX(), home.getY(), home.getZ()))
                    .color(Text.ACCENT));
        }
    }

    /**
     * Deletes one of the player's homes.
     */
    static void delete(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                       @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef player, @Nonnull String name){
        markActive(player);

        SirenPlayerComponent siren = store.ensureAndGetComponent(ref, SirenPlayerComponent.getComponentType());
        if(siren == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.home.failed"));
            return;
        }

        Map<String, Home> homes = siren.getHomes();
        Home removed = homes.remove(name.toLowerCase(Locale.ROOT));
        if(removed == null){
            context.sendMessage(Message.translation("server.commands.sirenscommands.home.unknown")
                    .param("name", name)
                    .color(Text.ERROR));
            return;
        }

        siren.setHomes(homes);

        context.sendMessage(Message.translation("server.commands.sirenscommands.delhome.deleted")
                .param("name", removed.getName())
                .color(Text.SUCCESS));
    }

    /**
     * Reads the player's homes, reporting the one failure that is not the
     * player's fault.
     *
     * @return the homes, or {@code null} if the component could not be read -
     *         in which case the caller has already been told and should stop.
     */
    private static Map<String, Home> read(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                                          @Nonnull Ref<EntityStore> ref){
        SirenPlayerComponent siren = store.ensureAndGetComponent(ref, SirenPlayerComponent.getComponentType());
        if(siren == null){
            context.sendMessage(Text.error("server.commands.sirenscommands.home.failed"));
            return null;
        }
        return siren.getHomes();
    }

    private static void markActive(@Nonnull PlayerRef player){
        if(player.getUuid() != null){
            AfkManager.markActive(player.getUuid());
        }
    }
}
