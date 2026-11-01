package plugin.siren.Utils;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import plugin.siren.SirensCommands;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Tells the owner when a newer release of the mod exists.
 *
 * <p>The API lists every version the owner may reasonably be on - the current
 * release plus any marked ignorable - so "outdated" means "on none of them".
 * The fetch happens on the shared scheduled executor, never on a world thread
 * or during boot, and carries timeouts: an unreachable API costs a log line,
 * not a hung server.</p>
 *
 * <p>Console gets the notice from the hourly check; an admin gets it once, in
 * game, when they join - gated by the {@code New-Version-Message} config key
 * so an owner who does not want the nag can turn it off.</p>
 */
public final class SirensCmdUpdateChecker {

    private static final String VERSIONS_URL = "https://api.mermaids.dev/versions/sirens-commands/release/";
    private static final String DOWNLOAD_URL = "https://www.mermaids.dev/sirens-commands/";
    private static final String ADMIN_PERMISSION = "sirenscommands.admin";
    private static final String MESSAGE_KEY = "server.updateChecker.sirenscommands.release.message";

    /** How long the API gets to answer before the check gives up, per phase. */
    private static final int TIMEOUT_MILLIS = 5_000;

    /**
     * The versions the API listed on the last successful fetch, newest first.
     * {@code null} until the first fetch completes, so a join that beats the
     * first check reports nothing rather than guessing.
     */
    @Nullable
    private static volatile List<String> latestVersions;

    private SirensCmdUpdateChecker(){
    }

    /**
     * Fetches the published version list from the API.
     *
     * @return the versions, newest first, or an empty list if the API could
     *         not be reached or said nothing readable.
     */
    @Nonnull
    public static List<String> getVersionStrings(){
        List<String> list = new ArrayList<>();
        try {
            URLConnection connection = URI.create(VERSIONS_URL).toURL().openConnection();
            connection.setConnectTimeout(TIMEOUT_MILLIS);
            connection.setReadTimeout(TIMEOUT_MILLIS);

            try(BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))){
                String line;
                while((line = reader.readLine()) != null){
                    extract(list, line, "<h1>{ version: ", " }</h1>");
                    extract(list, line, "<h3>{ ignore-version: ", " }</h3>");
                }
            }
        } catch(Exception e){
            SirensCommands.LOGGER.atInfo().log("Could not reach the Siren's Commands update API: " + e);
        }
        return list;
    }

    /** Pulls one {@code marker...end} value out of a line, if present. */
    private static void extract(@Nonnull List<String> list, @Nonnull String line,
                                @Nonnull String marker, @Nonnull String end){
        int start = line.indexOf(marker);
        if(start < 0){
            return;
        }
        int stop = line.indexOf(end, start);
        if(stop < 0){
            return;
        }
        list.add(line.substring(start + marker.length(), stop));
    }

    /**
     * Fetches the version list and logs to console if this build is outdated.
     * Called from the recurring check; safe to call from any thread.
     *
     * <p>Never throws - an exception here would silently kill the
     * {@code scheduleAtFixedRate} timer that calls it.</p>
     */
    public static void checkAndLog(){
        try {
            List<String> fetched = getVersionStrings();
            if(fetched.isEmpty()){
                return;
            }
            latestVersions = fetched;

            String newest = outdatedAgainst();
            if(newest != null){
                SirensCommands.LOGGER.atInfo().log(
                        Message.translation(MESSAGE_KEY).param("version", newest).getAnsiMessage());
            }
        } catch(Exception e){
            SirensCommands.LOGGER.atWarning().log("Update check failed: " + e);
        }
    }

    /**
     * Tells a joining admin, in game, that a newer release exists. Reads the
     * cached list only - never blocks on the network.
     *
     * <p>Silent for everyone else, when the config turned the notice off, or
     * when this build is current.</p>
     *
     * @param playerRef The player who just joined.
     */
    public static void notifyAdmin(@Nonnull PlayerRef playerRef){
        if(!SirensCommands.getConfig().isNewVersionMessage()){
            return;
        }
        if(!playerRef.hasPermission(ADMIN_PERMISSION) && !playerRef.hasPermission("*")){
            return;
        }

        String newest = outdatedAgainst();
        if(newest == null){
            return;
        }

        playerRef.sendMessage(Message.translation(MESSAGE_KEY)
                .param("version", newest)
                .color(Text.CYAN)
                .link(DOWNLOAD_URL));
    }

    /**
     * @return the newest published version if this build is on none of the
     *         acceptable ones, or {@code null} if it is current - or if the
     *         API has not answered yet, which must read as current rather
     *         than nagging about a release nobody has confirmed.
     */
    @Nullable
    private static String outdatedAgainst(){
        List<String> versions = latestVersions;
        if(versions == null || versions.isEmpty()){
            return null;
        }

        String running = SirensCommands.getVersion();
        for(String version : versions){
            if(version.equalsIgnoreCase(running)){
                return null;
            }
        }
        return versions.getFirst();
    }
}
