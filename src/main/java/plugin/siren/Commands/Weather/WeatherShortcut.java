package plugin.siren.Commands.Weather;

import com.hypixel.hytale.builtin.weather.resources.WeatherResource;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.type.weather.config.Weather;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractWorldCommand;
import com.hypixel.hytale.server.core.permissions.HytalePermissions;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;
import java.util.function.Supplier;

/**
 * The shared body of {@code /sun}, {@code /rain} and {@code /storm}: force one
 * named weather asset on the current world.
 *
 * <p>These have to be real commands rather than macro shortcuts because every
 * weather asset in the game is zone-named - there is no generic "rain", only
 * {@code Zone1_Rain}, {@code Zone3_Rain} and so on. Which asset each shortcut
 * points at therefore comes from the config, so a server built in another zone
 * retargets them without touching code.</p>
 *
 * <p>Gated at WorldEditor, matching vanilla {@code /weather}: this changes the
 * world for everybody standing in it.</p>
 */
abstract class WeatherShortcut extends AbstractWorldCommand {

    @Nonnull
    private final Supplier<String> assetId;

    /**
     * @param name        The command name.
     * @param description Its translation key.
     * @param assetId     Reads the configured asset id. A supplier rather than
     *                    a value because the config may be reloaded after this
     *                    command is constructed.
     */
    WeatherShortcut(@Nonnull String name, @Nonnull String description, @Nonnull Supplier<String> assetId){
        super(name, description);
        this.assetId = assetId;
        requirePermission(HytalePermissions.fromCommand("sirenscommands." + name));
        setPermissionGroups(HytalePermissionsProvider.GROUP_WORLD_EDITOR);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull World world, @Nonnull Store<EntityStore> store){
        String id = assetId.get();

        if(id == null || id.isBlank()){
            context.sendMessage(Text.error("server.commands.sirenscommands.weather.notConfigured"));
            return;
        }

        // Checked against the asset map rather than trusted: a mistyped id in
        // the config would otherwise be accepted here and only surface as a
        // world that quietly refuses to change weather.
        Weather weather = Weather.getAssetMap().getAsset(id);
        if(weather == null){
            context.sendMessage(Message.translation("server.commands.sirenscommands.weather.unknownAsset")
                    .param("asset", id)
                    .color(Text.ERROR));
            return;
        }

        var weatherResource = store.getResource(WeatherResource.getResourceType());
        weatherResource.setForcedWeather(id);

        var config = world.getWorldConfig();
        config.setForcedWeather(id);
        config.markChanged();

        context.sendMessage(Message.translation("server.commands.sirenscommands.weather.set")
                .param("world", world.getName())
                .param("asset", id)
                .color(Text.SUCCESS));
    }
}
