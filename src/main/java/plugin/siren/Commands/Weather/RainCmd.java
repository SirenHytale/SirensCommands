package plugin.siren.Commands.Weather;

import plugin.siren.SirensCommands;

/**
 * Brings on rain.
 *
 * <p>Which asset that means comes from {@code Weather-Rain-Id} in the config -
 * see {@link WeatherShortcut} for why it has to.</p>
 */
public class RainCmd extends WeatherShortcut {

    public RainCmd(){
        super("rain", "server.commands.sirenscommands.rain.desc",
                () -> SirensCommands.getConfig().getWeatherRainId());

        addAliases("rainy");
    }
}
