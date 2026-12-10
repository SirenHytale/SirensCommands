package plugin.siren.Utils;

import com.hypixel.hytale.builtin.model.ModelPlugin;
import com.hypixel.hytale.server.core.asset.type.model.config.ConditionalModelAttachments;
import com.hypixel.hytale.server.core.asset.type.model.config.ModelAsset;
import com.hypixel.hytale.server.core.asset.type.model.config.condition.ModelAttachmentCondition;
import com.hypixel.hytale.server.core.asset.type.model.config.condition.SeasonalCondition;
import com.hypixel.hytale.codec.EmptyExtraInfo;
import org.bson.BsonDocument;
import org.bson.BsonValue;
import plugin.siren.SirensCommands;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.MonthDay;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

/**
 * The festive seasons Update 8 added: model attachments (a Santa hat on a
 * Kweebec sapling, say) that only show between two calendar days.
 *
 * <p>Server 0.8.0-pre.8 keeps these as {@code "Seasonal"} conditions on a
 * model's {@code ConditionalAttachments}, each with a {@code Start} and
 * {@code End} day ({@code MM-dd}, an End before Start runs into the next year)
 * and a time zone (UTC by default). A world can switch them all off with its
 * {@code IsSeasonalModelAttachmentsEnabled} setting, and vanilla's
 * {@code /model seasondate} pretends today is another day for every world.</p>
 *
 * <p>Windows are read from every loaded model asset, so festive models a mod
 * adds show up too. {@link SeasonalCondition} keeps its days in protected
 * fields with no getters, so each condition is read back through its own
 * public codec rather than by reflection.</p>
 */
public final class Seasons {

    private static final DateTimeFormatter LABEL = DateTimeFormatter.ofPattern("MMM d", Locale.US);
    private static final DateTimeFormatter MONTH_DAY = DateTimeFormatter.ofPattern("MM-dd");

    /** How many model names a window lists before it says "and N more". */
    private static final int NAMES_SHOWN = 4;

    private Seasons(){
    }

    /**
     * One festive date range and the models that dress up during it.
     *
     * @param models display names, sorted, de-duplicated.
     */
    public record Window(@Nonnull MonthDay start, @Nonnull MonthDay end, @Nonnull ZoneId zone,
                         @Nonnull List<String> models) {

        /** @return today in this window's time zone, or the vanilla override when one is set. */
        @Nonnull
        public MonthDay today(){
            MonthDay override = SeasonalCondition.getTodayOverride();
            return override != null ? override : MonthDay.from(Instant.now().atZone(zone));
        }

        /** The same test {@code SeasonalCondition.isMet} makes, without the world gate. */
        public boolean isActive(){
            MonthDay today = today();
            if(start.isAfter(end)){
                return !today.isBefore(start) || !today.isAfter(end);
            }
            return !today.isBefore(start) && !today.isAfter(end);
        }

        /** @return whole days until this window next opens (0 if it opens today). */
        public long daysUntilStart(){
            LocalDate today = today().atYear(currentYear());
            LocalDate next = start.atYear(today.getYear());
            if(next.isBefore(today)){
                next = start.atYear(today.getYear() + 1);
            }
            return ChronoUnit.DAYS.between(today, next);
        }

        private int currentYear(){
            return Instant.now().atZone(zone).getYear();
        }

        @Nonnull
        public String startLabel(){
            return LABEL.format(start.atYear(2000));
        }

        @Nonnull
        public String endLabel(){
            // Year 2000 is a leap year, so Feb 29 formats.
            return LABEL.format(end.atYear(2000));
        }

        /** "Kweebec Sapling, Trork" or "A, B, C, D and 3 more". */
        @Nonnull
        public String modelSummary(){
            if(models.size() <= NAMES_SHOWN){
                return String.join(", ", models);
            }
            return String.join(", ", models.subList(0, NAMES_SHOWN)) + " and " + (models.size() - NAMES_SHOWN) + " more";
        }
    }

    /**
     * Every festive window among the loaded models, sorted by the day it
     * opens. Models sharing the exact same range are one window.
     */
    @Nonnull
    public static List<Window> windows(){
        Map<String, TreeSet<String>> modelsByRange = new LinkedHashMap<>();
        Map<String, Object[]> rangeParts = new LinkedHashMap<>();

        // Copied first: the asset map is read without its lock, and an asset
        // reload mid-iteration must not throw out of here.
        List<ModelAsset> models;
        try {
            models = new ArrayList<>(ModelAsset.getAssetMap().getAssetMap().values());
        } catch(RuntimeException e){
            return List.of();
        }
        for(ModelAsset model : models){
            if(model == null){
                continue;
            }
            Map<String, ConditionalModelAttachments> conditional = model.getConditionalAttachments();
            if(conditional == null){
                continue;
            }
            for(ConditionalModelAttachments entry : conditional.values()){
                if(entry == null || entry.isDisabled() || entry.getConditions() == null){
                    continue;
                }
                for(ModelAttachmentCondition condition : entry.getConditions()){
                    if(!(condition instanceof SeasonalCondition seasonal)){
                        continue;
                    }
                    Object[] parts = read(seasonal);
                    if(parts == null){
                        continue;
                    }
                    String range = parts[0] + "|" + parts[1] + "|" + parts[2];
                    rangeParts.putIfAbsent(range, parts);
                    modelsByRange.computeIfAbsent(range, k -> new TreeSet<>()).add(displayName(model.getId()));
                }
            }
        }

        List<Window> windows = new ArrayList<>();
        for(Map.Entry<String, TreeSet<String>> range : modelsByRange.entrySet()){
            Object[] parts = rangeParts.get(range.getKey());
            windows.add(new Window((MonthDay) parts[0], (MonthDay) parts[1], (ZoneId) parts[2],
                    List.copyOf(range.getValue())));
        }
        windows.sort(Comparator.comparing(Window::start));
        return windows;
    }

    /** @return the windows open today, in the order they open. */
    @Nonnull
    public static List<Window> active(){
        List<Window> open = new ArrayList<>();
        for(Window window : windows()){
            if(window.isActive()){
                open.add(window);
            }
        }
        return open;
    }

    /** @return the closed window that opens next, or {@code null} if there are none. */
    @Nullable
    public static Window next(){
        return next(windows());
    }

    /** {@link #next()} over windows already read. */
    @Nullable
    public static Window next(@Nonnull List<Window> windows){
        Window best = null;
        for(Window window : windows){
            if(window.isActive()){
                continue;
            }
            if(best == null || window.daysUntilStart() < best.daysUntilStart()){
                best = window;
            }
        }
        return best;
    }

    /**
     * Asks the model plugin to re-check every model's seasonal looks in every
     * world now, rather than at its next periodic refresh. A no-op if the
     * vanilla Model plugin is not running.
     */
    public static void refreshLooks(){
        try {
            ModelPlugin plugin = ModelPlugin.get();
            if(plugin != null){
                plugin.refreshConditionalAttachments();
            }
        } catch(RuntimeException | LinkageError e){
            SirensCommands.LOGGER.atWarning().withCause(e).log("Could not refresh seasonal model looks");
        }
    }

    /**
     * Reads a condition's start, end and zone back through its codec.
     *
     * @return {@code {MonthDay start, MonthDay end, ZoneId zone}}, or
     *         {@code null} for a condition that does not parse.
     */
    // Every Codec.encode form is deprecated in 0.8.0-pre.8 with no successor
    // yet (EmptyExtraInfo carries a "replace with pooled ExtraInfo" TODO).
    @SuppressWarnings("deprecation")
    @Nullable
    private static Object[] read(@Nonnull SeasonalCondition condition){
        try {
            BsonValue encoded = SeasonalCondition.CODEC.encode(condition, EmptyExtraInfo.EMPTY);
            if(encoded == null || !encoded.isDocument()){
                return null;
            }
            BsonDocument document = encoded.asDocument();
            MonthDay start = monthDay(document, "Start");
            MonthDay end = monthDay(document, "End");
            if(start == null || end == null){
                return null;
            }
            ZoneId zone = ZoneOffset.UTC;
            BsonValue zoneValue = document.get("TimeZone");
            if(zoneValue != null && zoneValue.isString()){
                try {
                    zone = ZoneId.of(zoneValue.asString().getValue());
                } catch(DateTimeException e){
                    // The engine treats an unknown zone as "never met"; so do we.
                    return null;
                }
            }
            return new Object[]{start, end, zone};
        } catch(RuntimeException e){
            return null;
        }
    }

    @Nullable
    private static MonthDay monthDay(@Nonnull BsonDocument document, @Nonnull String key){
        BsonValue value = document.get(key);
        if(value == null || !value.isString()){
            return null;
        }
        try {
            return MonthDay.parse(value.asString().getValue(), MONTH_DAY);
        } catch(DateTimeException e){
            return null;
        }
    }

    /** "Kweebec_Sapling" -> "Kweebec Sapling". */
    @Nonnull
    private static String displayName(@Nullable String id){
        if(id == null || id.isBlank()){
            return "?";
        }
        return id.replace('_', ' ').strip();
    }
}
