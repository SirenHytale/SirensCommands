package plugin.siren.Utils.UI;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.protocol.packets.interface_.Page;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import plugin.siren.ECS.Components.SirenPlayerComponent;
import plugin.siren.SirensCommands;
import plugin.siren.Utils.Text;

import javax.annotation.Nonnull;

/**
 * The server's rules as a page, with an Accept button.
 *
 * <p>Opened by {@code /rules}, and on join for a player whose accepted
 * {@code Rules-Version} is behind the config's (see
 * {@link plugin.siren.Events.PlayerReadyEventSC}). Accepting stores the current
 * version on the player; raising {@code Rules-Version} after editing the rules
 * asks everyone again. "Later" just closes: nobody is kicked or frozen for
 * not accepting, they are asked again next time they join.</p>
 *
 * <p>Built on the CustomUI page system ({@code InteractiveCustomUIPage}), not
 * on Update 8's new server-side UI pages: the engine marks those "not yet
 * ready for production use", and their views ship inside the client, so a
 * mod cannot add one.</p>
 */
public class RulesPage extends InteractiveCustomUIPage<RulesPage.RulesEventData> {

    private static final String PAGE = "Pages/SirensCommands/RulesPage.ui";
    private static final String ROW = "Pages/SirensCommands/Parts/RuleRow.ui";
    private static final String LANG = "server.customUI.sirenscommands.rules.";

    public RulesPage(@Nonnull PlayerRef playerRef){
        super(playerRef, CustomPageLifetime.CanDismiss, RulesEventData.CODEC);
    }

    /**
     * @return whether this player still has to accept the current rules: the
     *         owner wrote some, and the version they accepted is older.
     */
    public static boolean needsAcceptance(@Nonnull SirenPlayerComponent siren){
        var config = SirensCommands.getConfig();
        return config.getRulesLines().length > 0
                && siren.getRulesAcceptedVersion() < config.getRulesVersion();
    }

    /**
     * Opens the page for the player behind {@code ref}. World thread only.
     *
     * @param onlyIfFree when {@code true}, leaves the player alone if another
     *                   page is already open (another mod's welcome screen,
     *                   say) rather than replacing it.
     * @return whether the page was opened.
     */
    public static boolean open(@Nonnull Ref<EntityStore> ref, boolean onlyIfFree){
        if(!ref.isValid()){
            return false;
        }
        Store<EntityStore> store = ref.getStore();
        Player player = store.getComponent(ref, Player.getComponentType());
        PlayerRef playerRef = store.getComponent(ref, PlayerRef.getComponentType());
        if(player == null || playerRef == null){
            return false;
        }
        if(onlyIfFree && player.getPageManager().getCustomPage() != null){
            return false;
        }
        player.getPageManager().openCustomPage(ref, store, new RulesPage(playerRef));
        return true;
    }

    @Override
    public void build(@Nonnull Ref<EntityStore> ref, @Nonnull UICommandBuilder commandBuilder,
                      @Nonnull UIEventBuilder eventBuilder, @Nonnull Store<EntityStore> store){
        commandBuilder.append(PAGE);

        String[] rules = SirensCommands.getConfig().getRulesLines();
        SirenPlayerComponent siren = store.getComponent(ref, SirenPlayerComponent.getComponentType());
        boolean accepted = siren != null && !needsAcceptance(siren);

        commandBuilder.set("#RulesTitle.TextSpans", Message.translation(LANG + "title"));
        commandBuilder.set("#RulesIntro.TextSpans", Message.translation(accepted ? LANG + "introAccepted" : LANG + "intro"));

        commandBuilder.clear("#RulesList");
        for(int i = 0; i < rules.length; i++){
            commandBuilder.append("#RulesList", ROW);
            String row = "#RulesList[" + i + "]";
            // .Text, not .TextSpans: the rule is the owner's own words from the
            // config, shown exactly as written.
            commandBuilder.set(row + " #RuleNumber.TextSpans", Message.translation(LANG + "number").param("number", i + 1));
            commandBuilder.set(row + " #RuleText.Text", rules[i] == null ? "" : rules[i]);
        }

        commandBuilder.set("#RulesFooter.TextSpans", Message.translation(accepted ? LANG + "footerAccepted" : LANG + "footer"));

        commandBuilder.set("#AcceptButton.Visible", !accepted);
        commandBuilder.set("#AcceptButton.TextSpans", Message.translation(LANG + "accept"));
        commandBuilder.set("#LaterButton.TextSpans", Message.translation(accepted ? LANG + "close" : LANG + "later"));

        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#AcceptButton",
                EventData.of(RulesEventData.KEY_ACTION, RulesEventData.ACTION_ACCEPT));
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#LaterButton",
                EventData.of(RulesEventData.KEY_ACTION, RulesEventData.ACTION_LATER));
    }

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store,
                                @Nonnull RulesEventData data){
        if(RulesEventData.ACTION_ACCEPT.equals(data.action)){
            // ensureAndGet: a player who somehow has no component yet still
            // gets their acceptance recorded rather than silently dropped.
            SirenPlayerComponent siren = store.ensureAndGetComponent(ref, SirenPlayerComponent.getComponentType());
            if(siren != null){
                siren.setRulesAcceptedVersion(SirensCommands.getConfig().getRulesVersion());
                this.playerRef.sendMessage(Text.success(LANG + "accepted"));
            }
        }else if(RulesEventData.ACTION_LATER.equals(data.action)){
            SirenPlayerComponent siren = store.getComponent(ref, SirenPlayerComponent.getComponentType());
            if(siren != null && needsAcceptance(siren)){
                this.playerRef.sendMessage(Text.line(LANG + "deferred"));
            }
        }

        // Page.None is how a custom page is closed.
        Player player = store.getComponent(ref, Player.getComponentType());
        if(player != null){
            player.getPageManager().setPage(ref, store, Page.None);
        }
    }

    public static class RulesEventData {
        static final String KEY_ACTION = "Action";

        static final String ACTION_ACCEPT = "accept";
        static final String ACTION_LATER = "later";

        public static final BuilderCodec<RulesEventData> CODEC =
                BuilderCodec.builder(RulesEventData.class, RulesEventData::new)
                        .append(new KeyedCodec<String>(KEY_ACTION, Codec.STRING),
                                (entry, value) -> entry.action = value, entry -> entry.action)
                        .add()
                        .build();

        private String action;

        public RulesEventData(){
        }
    }
}
