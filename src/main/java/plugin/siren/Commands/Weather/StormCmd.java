package plugin.siren.Commands.Weather;

import plugin.siren.SirensCommands;

/**
 * Brings on a storm.
 *
 * <p>Which asset that means comes from {@code Weather-Storm-Id} in the config -
 * see {@link WeatherShortcut} for why it has to.</p>
 */
public class StormCmd extends WeatherShortcut {

    public StormCmd(){
        super("storm", "server.commands.sirenscommands.storm.desc",
                () -> SirensCommands.getConfig().getWeatherStormId());

        addAliases("thunder", "stormy");
    }
}
