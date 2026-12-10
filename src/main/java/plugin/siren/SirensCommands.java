package plugin.siren;

import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.event.EventRegistration;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.event.events.player.PlayerChatEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerSetupConnectEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerReadyEvent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.universe.world.events.AllWorldsLoadedEvent;
import com.hypixel.hytale.server.core.universe.world.events.StartWorldEvent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.Config;
import plugin.siren.ECS.Components.SirenPlayerComponent;
import plugin.siren.ECS.Systems.SirenActivitySystem;
import plugin.siren.ECS.Systems.SirenDeathSystem;
import plugin.siren.ECS.Systems.SirenWarmupDamageSystem;
import plugin.siren.Events.AllWorldsLoadedEventSC;
import plugin.siren.Events.StartWorldEventSC;
import plugin.siren.Events.PlayerChatEventSC;
import plugin.siren.Events.PlayerDisconnectEventSC;
import plugin.siren.Events.PlayerSetupConnectEventSC;
import plugin.siren.Events.PlayerReadyEventSC;
import plugin.siren.Utils.Config.SirensConfig;
import plugin.siren.Utils.ChatModeration;
import plugin.siren.Utils.Data.MailboxData;
import plugin.siren.Utils.Data.ModerationData;
import plugin.siren.Utils.Data.PlayerIndexData;
import plugin.siren.Utils.MailManager;
import plugin.siren.Utils.HStats;
import plugin.siren.Utils.ModScheduler;
import plugin.siren.Utils.PlayerIndex;
import plugin.siren.Commands.PlayersCmd;
import plugin.siren.Commands.SirensCmdListCmd;
import plugin.siren.Commands.Admin.BroadcastCmd;
import plugin.siren.Commands.Admin.BroadcastTitleCmd;
import plugin.siren.Commands.Admin.WorldPresetCmd;
import plugin.siren.Commands.Admin.KitCmd;
import plugin.siren.Commands.Admin.MotdCmd;
import plugin.siren.Commands.Admin.RulesCmd;
import plugin.siren.Commands.Afk.AfkCmd;
import plugin.siren.Commands.Home.DelHomeCmd;
import plugin.siren.Commands.Home.HomeCmd;
import plugin.siren.Commands.Home.HomesCmd;
import plugin.siren.Commands.Home.SetHomeCmd;
import plugin.siren.Commands.Info.FirstJoinCmd;
import plugin.siren.Commands.Info.ModsCmd;
import plugin.siren.Commands.Info.PlaytimeCmd;
import plugin.siren.Commands.Info.SeasonCmd;
import plugin.siren.Commands.Info.SeenCmd;
import plugin.siren.Commands.Info.WhoisCmd;
import plugin.siren.Commands.Mail.MailCmd;
import plugin.siren.Commands.Moderation.LockdownCmd;
import plugin.siren.Commands.Moderation.MuteChatCmd;
import plugin.siren.Commands.Moderation.MuteCmd;
import plugin.siren.Commands.Moderation.SlowChatCmd;
import plugin.siren.Commands.Msg.IgnoreCmd;
import plugin.siren.Commands.Msg.IgnoreListCmd;
import plugin.siren.Commands.Msg.MsgCmd;
import plugin.siren.Commands.Msg.UnignoreCmd;
import plugin.siren.Commands.Nick.NickCmd;
import plugin.siren.Commands.Nick.RealNameCmd;
import plugin.siren.Commands.Staff.HelpOpCmd;
import plugin.siren.Commands.Staff.ReportCmd;
import plugin.siren.Commands.Staff.StaffCmd;
import plugin.siren.Commands.Msg.MsgToggleCmd;
import plugin.siren.Commands.Msg.ReplyCmd;
import plugin.siren.Commands.Msg.SocialSpyCmd;
import plugin.siren.Commands.Tpa.TpAcceptCmd;
import plugin.siren.Commands.Tpa.TpCancelCmd;
import plugin.siren.Commands.Tpa.TpDenyCmd;
import plugin.siren.Commands.Tpa.TpaCmd;
import plugin.siren.Commands.Tpa.TpaHereCmd;
import plugin.siren.Commands.Util.BackCmd;
import plugin.siren.Commands.Util.ClearInvCmd;
import plugin.siren.Commands.Util.CondenseCmd;
import plugin.siren.Commands.Util.GodCmd;
import plugin.siren.Commands.Util.JumpCmd;
import plugin.siren.Commands.Util.RepairCmd;
import plugin.siren.Commands.Util.SortInvCmd;
import plugin.siren.Commands.Util.ThruCmd;
import plugin.siren.Commands.Util.TpHereCmd;
import plugin.siren.Commands.Util.TrashCmd;
import plugin.siren.Commands.Util.HealCmd;
import plugin.siren.Commands.Util.NearCmd;
import plugin.siren.Commands.Util.RtpCmd;
import plugin.siren.Commands.Util.TpAllCmd;
import plugin.siren.Commands.Util.TpWorldCmd;
import plugin.siren.Commands.Weather.RainCmd;
import plugin.siren.Commands.Weather.StormCmd;
import plugin.siren.Commands.Weather.SunCmd;

import javax.annotation.Nonnull;

public class SirensCommands extends JavaPlugin {

    private static SirensCommands plugin;
    public static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private ComponentType<EntityStore, SirenPlayerComponent> sirenPlayerComponent;

    @Nonnull
    private final Config<SirensConfig> config;
    @Nonnull
    private final Config<PlayerIndexData> playerIndex;
    @Nonnull
    private final Config<MailboxData> mailboxes;
    @Nonnull
    private final Config<ModerationData> moderation;
    private HStats hStats;

    public SirensCommands(@Nonnull JavaPluginInit init){
        super(init);
        plugin = this;

        // withConfig has to run before setup, so both files are declared here.
        this.config = this.withConfig("Config", SirensConfig.CODEC);
        // Data/ rather than beside Config: this one is written BY the server and
        // should not read as something an owner is invited to hand-edit.
        this.playerIndex = this.withConfig("Data/PlayerIndex", PlayerIndexData.CODEC);
        this.mailboxes = this.withConfig("Data/Mailboxes", MailboxData.CODEC);
        this.moderation = this.withConfig("Data/Moderation", ModerationData.CODEC);

        // HStats schedules on ModScheduler (Server API 0.8 has no HytaleServer.SCHEDULED_EXECUTOR); open it first so a
        // reload after shutdown() can schedule again.
        ModScheduler.open();
        this.hStats = new HStats("56a8c866-7826-4eab-a0ac-116491f4fc60", getVersion());
    }

    @Override
    protected void setup(){
        LOGGER.atInfo().log("===---==---==---== SIREN'S COMMANDS ==---==---==---===");
        LOGGER.atInfo().log("Siren's Commands has begun to load.");

        EventRegistration<String, PlayerReadyEvent> playerReadyEventRegistration = this.getEventRegistry().registerGlobal(PlayerReadyEvent.class, PlayerReadyEventSC::onPlayerReadyEvent);
        if(playerReadyEventRegistration != null && playerReadyEventRegistration.isRegistered()) {
            LOGGER.atInfo().log("Registered Player Ready Event.");
        }else{
            LOGGER.atSevere().log("Failed to register Player Ready Event.");
        }

        EventRegistration<Void, PlayerDisconnectEvent> playerDisconnectEventRegistration = this.getEventRegistry().registerGlobal(PlayerDisconnectEvent.class, PlayerDisconnectEventSC::onPlayerDisconnect);
        if(playerDisconnectEventRegistration != null && playerDisconnectEventRegistration.isRegistered()) {
            LOGGER.atInfo().log("Registered Player Disconnect Event.");
        }else{
            LOGGER.atSevere().log("Failed to register Player Disconnect Event.");
        }

        // registerGlobal, not register: PlayerChatEvent is IAsyncEvent<String>
        // (a chat channel key) like PlayerReadyEvent, so it takes the same
        // "any key" overload rather than PlayerDisconnectEvent's unkeyed one.
        EventRegistration<String, PlayerChatEvent> playerChatEventRegistration = this.getEventRegistry().registerGlobal(PlayerChatEvent.class, PlayerChatEventSC::onPlayerChatEvent);
        if(playerChatEventRegistration != null && playerChatEventRegistration.isRegistered()) {
            LOGGER.atInfo().log("Registered Player Chat Event.");
        }else{
            LOGGER.atSevere().log("Failed to register Player Chat Event.");
        }

        // The cancellable one - it fires before the player has an entity,
        // which is what /lockdown needs to refuse a connection.
        EventRegistration<Void, PlayerSetupConnectEvent> playerSetupConnectEventRegistration = this.getEventRegistry().registerGlobal(PlayerSetupConnectEvent.class, PlayerSetupConnectEventSC::onPlayerSetupConnect);
        if(playerSetupConnectEventRegistration != null && playerSetupConnectEventRegistration.isRegistered()) {
            LOGGER.atInfo().log("Registered Player Setup Connect Event.");
        }else{
            LOGGER.atSevere().log("Failed to register Player Setup Connect Event.");
        }

        // A world that was unloaded when a lockdown was lifted gets its
        // settings back when it next starts.
        EventRegistration<String, StartWorldEvent> startWorldEventRegistration = this.getEventRegistry().registerGlobal(StartWorldEvent.class, StartWorldEventSC::onStartWorld);
        if(startWorldEventRegistration != null && startWorldEventRegistration.isRegistered()) {
            LOGGER.atInfo().log("Registered Start World Event.");
        }else{
            LOGGER.atSevere().log("Failed to register Start World Event.");
        }

        EventRegistration<Void, AllWorldsLoadedEvent> allWorldsLoadedEventRegistration = this.getEventRegistry().registerGlobal(AllWorldsLoadedEvent.class, AllWorldsLoadedEventSC::onAllWorldsLoaded);
        if(allWorldsLoadedEventRegistration != null && allWorldsLoadedEventRegistration.isRegistered()) {
            LOGGER.atInfo().log("Registered All Worlds Loaded Event.");
        }else{
            LOGGER.atSevere().log("Failed to register All Worlds Loaded Event.");
        }

        // Registered WITH a persistence key - homes and messaging preferences
        // have to survive a restart.
        this.sirenPlayerComponent = this.getEntityStoreRegistry().registerComponent(SirenPlayerComponent.class, "SirensCommandsPlayer", SirenPlayerComponent.CODEC);
        if(this.sirenPlayerComponent != null) {
            LOGGER.atInfo().log("Registered Siren Player Component.");
        }else{
            LOGGER.atSevere().log("Failed to register Siren Player Component.");
        }

        // Written back on every boot so the owner always has a file on disk
        // holding every key at its current value - including keys added by an
        // upgrade, which would otherwise stay invisible until somebody read the
        // changelog. Values already in the file are preserved: they were
        // decoded into the config before setup ran.
        this.config.save();

        PlayerIndex.init(this.playerIndex);
        MailManager.init(this.mailboxes);
        ChatModeration.init(this.moderation);
        LOGGER.atInfo().log("Loaded the player index, mailboxes and moderation state.");

        this.getEntityStoreRegistry().registerSystem(new SirenActivitySystem(SirenActivitySystem.TICK_INTERVAL_SECONDS));
        this.getEntityStoreRegistry().registerSystem(new SirenDeathSystem());
        this.getEntityStoreRegistry().registerSystem(new SirenWarmupDamageSystem());

        registerCommands();

        LOGGER.atInfo().log("Successfully registered all commands.");
        LOGGER.atInfo().log("Version " + getVersion() + " of Siren's Commands has successfully loaded.");

        // The update check is NOT run here: it is an HTTP fetch, and setup runs
        // on the boot path. AllWorldsLoadedEventSC schedules it a few seconds
        // after the server is up, and hourly from then on.

        LOGGER.atInfo().log("===---==---==---==---==---==---==---==---==---==---===");
    }

    /**
     * Registers every command this mod owns.
     *
     * <p>Grouped the way {@code /sirenscommands} lists them, so adding a
     * command and forgetting to list it is visible here rather than only in
     * game.</p>
     */
    private void registerCommands(){
        var registry = this.getCommandRegistry();

        // The mod itself
        registry.registerCommand(new SirensCmdListCmd());
        registry.registerCommand(new PlayersCmd());
        registry.registerCommand(new ModsCmd());

        // Private messaging
        registry.registerCommand(new MsgCmd());
        registry.registerCommand(new ReplyCmd());
        registry.registerCommand(new MsgToggleCmd());
        registry.registerCommand(new SocialSpyCmd());
        registry.registerCommand(new MailCmd());
        registry.registerCommand(new IgnoreCmd());
        registry.registerCommand(new UnignoreCmd());
        registry.registerCommand(new IgnoreListCmd());

        // Teleport requests
        registry.registerCommand(new TpaCmd());
        registry.registerCommand(new TpaHereCmd());
        registry.registerCommand(new TpAcceptCmd());
        registry.registerCommand(new TpDenyCmd());
        registry.registerCommand(new TpCancelCmd());

        // Homes
        registry.registerCommand(new SetHomeCmd());
        registry.registerCommand(new HomeCmd());
        registry.registerCommand(new HomesCmd());
        registry.registerCommand(new DelHomeCmd());

        // Who has played here
        registry.registerCommand(new PlaytimeCmd());
        registry.registerCommand(new SeasonCmd());
        registry.registerCommand(new SeenCmd());
        registry.registerCommand(new FirstJoinCmd());
        registry.registerCommand(new WhoisCmd());
        registry.registerCommand(new AfkCmd());
        registry.registerCommand(new NickCmd());
        registry.registerCommand(new RealNameCmd());
        registry.registerCommand(new StaffCmd());

        // Movement and upkeep
        registry.registerCommand(new RtpCmd());
        registry.registerCommand(new NearCmd());
        registry.registerCommand(new TpAllCmd());
        registry.registerCommand(new TpWorldCmd());
        registry.registerCommand(new BackCmd());
        registry.registerCommand(new HealCmd());
        registry.registerCommand(new ClearInvCmd());
        registry.registerCommand(new RepairCmd());
        registry.registerCommand(new GodCmd());
        registry.registerCommand(new JumpCmd());
        registry.registerCommand(new ThruCmd());
        registry.registerCommand(new TpHereCmd());
        registry.registerCommand(new TrashCmd());
        registry.registerCommand(new CondenseCmd());
        registry.registerCommand(new SortInvCmd());

        // Weather
        registry.registerCommand(new SunCmd());
        registry.registerCommand(new RainCmd());
        registry.registerCommand(new StormCmd());

        // Server voice
        registry.registerCommand(new BroadcastCmd());
        registry.registerCommand(new BroadcastTitleCmd());
        registry.registerCommand(new MotdCmd());
        registry.registerCommand(new RulesCmd());
        registry.registerCommand(new KitCmd());
        registry.registerCommand(new HelpOpCmd());
        registry.registerCommand(new ReportCmd());

        // Chat and connection moderation
        registry.registerCommand(MuteCmd.mute());
        registry.registerCommand(MuteCmd.unmute());
        registry.registerCommand(new MuteChatCmd());
        registry.registerCommand(new SlowChatCmd());
        registry.registerCommand(new LockdownCmd());
        registry.registerCommand(new WorldPresetCmd());
    }

    @Override
    protected void shutdown(){
        LOGGER.atInfo().log("===---==---==---== SIREN'S COMMANDS ==---==---==---===");
        LOGGER.atInfo().log("Siren's Commands has begun to shutdown.");
        LOGGER.atInfo().log("Saving any necessary data.");

        // Force the write: playtime accrued since the last periodic save would
        // otherwise be lost on a clean stop, which is the one case where losing
        // it is entirely avoidable.
        PlayerIndex.persist(true);

        if(this.hStats != null){
            this.hStats.close();
        }
        AllWorldsLoadedEventSC.reset();
        // Last: drops the pending metrics and update-check tasks and ends the mod's timer thread.
        ModScheduler.shutdown();

        LOGGER.atInfo().log("Version " + getVersion() + " of Siren's Commands has successfully shutdown.");
        LOGGER.atInfo().log("===---==---==---==---==---==---==---==---==---==---===");
    }

    public ComponentType<EntityStore, SirenPlayerComponent> getSirenPlayerComponentType(){
        return sirenPlayerComponent;
    }

    @Nonnull
    public static SirensConfig getConfig(){
        return plugin.config.get();
    }

    public static SirensCommands get(){
        return plugin;
    }

    /**
     * The mod's version, read from the manifest rather than a constant so the
     * two can never drift: bumping {@code manifest.json} is the whole version
     * bump.
     *
     * @return the version string, e.g. {@code 1.1.0}.
     */
    public static String getVersion(){
        return plugin.getManifest().getVersion().toString();
    }
}
