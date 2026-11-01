package plugin.siren.Commands.Weather;

import plugin.siren.SirensCommands;

/**
 * Clears the sky.
 *
 * <p>Which asset that means comes from {@code Weather-Sun-Id} in the config -
 * see {@link WeatherShortcut} for why it has to.</p>
 */
public class SunCmd extends WeatherShortcut {

    public SunCmd(){
        super("sun", "server.commands.sirenscommands.sun.desc",
                () -> SirensCommands.getConfig().getWeatherSunId());

        addAliases("clearweather", "sunny");
    }
}
