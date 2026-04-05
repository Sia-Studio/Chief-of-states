// file: src/main/java/fr/example/map/ui/StateInfoController.java
package fr.example.map.ui;

import fr.example.GameContext;
import fr.example.buildings.BuildingDef;
import fr.example.buildings.BuildingService;
import fr.example.buildings.construction.ConstructionMode;
import fr.example.game.country.CountryRuntime;
import fr.example.gui.GuiContext;
import fr.example.map.State;
import fr.example.map.country.CountryData;
import fr.example.map.country.CountryService;
import fr.example.translations.TranslationManager;

import java.lang.reflect.Method;
import java.util.*;

public final class StateInfoController {

    private static final String FLAG_FALLBACK_PREFIX = "textures/flags/DRP_";
    private static final String FLAG_FALLBACK_SUFFIX = ".png";

    private static final String UNKNOWN_ICON = "textures/icons/unknown.png";

    private static State lastState = null;

    private StateInfoController() {}

    public static State getLastState() { return lastState; }

    public static void clear() {

        lastState = null;

        GuiContext.set("state_has_state", "0");

        GuiContext.set("state_id", "");
        GuiContext.set("state_is_owner", "false");

        GuiContext.set("state_name", "");
        GuiContext.set("state_population", "0");
        GuiContext.set("state_max_slot", "0");

        GuiContext.set("state_pop_retired", "0");
        GuiContext.set("state_pop_disabled", "0");
        GuiContext.set("state_pop_employed", "0");
        GuiContext.set("state_pop_unemployed", "0");
        GuiContext.set("state_pop_children", "0");

        GuiContext.set("state_buildings_total", "0");
        GuiContext.set("state_buildings_queued_total", "0");

        GuiContext.set("state_buildings.count", "0");

        GuiContext.set("state_owner_id", "");
        GuiContext.set("state_owner_tag", "");
        GuiContext.set("state_owner_flag", "");
        GuiContext.set("state_owner_name", "");

        GuiContext.set("state.legitimate_claims.count", "0");
        GuiContext.set("state.fragile_claims.count", "0");

        GuiContext.set("state_retrocede_visible", "false");
    }

    public static void update(State state) {

        if (state == null || state.isOcean()) {
            clear();
            return;
        }

        lastState = state;

        GuiContext.set("state_has_state", "1");
        GuiContext.set("state_id", safe(state.getId()));

        GuiContext.set("state_name", safe(state.getId()));
        GuiContext.set("state_population", String.valueOf(state.getPopulation()));
        GuiContext.set("state_max_slot", String.valueOf(state.getMaxSlot()));

        // =================================================
        // OWNER
        // =================================================
        String ownerId = state.getOwner();

        GuiContext.set("state_owner_id", safe(ownerId));
        GuiContext.set("state_owner_tag", safe(ownerId));
        GuiContext.set("state_owner_flag", resolveFlagPath(ownerId));
        GuiContext.set("state_owner_name", resolveCountryDisplayName(ownerId));

        CountryRuntime player = GameContext.getPlayerCountryOrNull();
        boolean isOwner = player != null
                && player.getId() != null
                && ownerId != null
                && player.getId().equalsIgnoreCase(ownerId);

        GuiContext.set("state_is_owner", isOwner ? "true" : "false");
        GuiContext.set("state_retrocede_visible", isOwner ? "true" : "false");

        // =================================================
        // CLAIMS
        // =================================================
        injectClaims("state.legitimate_claims", state.getLegitimateClaim());
        injectClaims("state.fragile_claims", state.getFragileClaim());

        // =================================================
        // POP TYPES SAFE
        // =================================================
        injectPopTypesSafe(state);

        // =================================================
        // BUILDINGS TOTAL BUILT
        // =================================================
        Map<String, Long> builtMap = state.getBuildings();
        if (builtMap == null) builtMap = Collections.emptyMap();

        long builtTotal = 0L;
        for (long v : builtMap.values()) builtTotal += Math.max(0L, v);

        GuiContext.set("state_buildings_total", String.valueOf(builtTotal));

        // =================================================
        // BUILDINGS QUEUED (cantons du state) via snapshotQueue()
        // =================================================
        Map<String, Long> queuedByBuilding = computeQueuedByBuildingForState(state);

        long queuedTotal = 0L;
        for (long v : queuedByBuilding.values()) queuedTotal += Math.max(0L, v);

        GuiContext.set("state_buildings_queued_total", String.valueOf(queuedTotal));

        // =================================================
        // ✅ BUILDINGS LIST = TOUS LES DEFS (même à 0)
        // =================================================
        List<BuildingDef> defs = BuildingService.getAllDefs();
        if (defs == null) defs = Collections.emptyList();

        defs.removeIf(Objects::isNull);
        defs.sort(Comparator.comparing(d -> {
            String id = (d == null || d.getId() == null) ? "" : d.getId();
            return id;
        }, String.CASE_INSENSITIVE_ORDER));

        GuiContext.set("state_buildings.count", String.valueOf(defs.size()));

        for (int i = 0; i < defs.size(); i++) {

            BuildingDef def = defs.get(i);
            if (def == null) continue;

            String bid = safe(def.getId());

            long built = Math.max(0L, state.getBuilding(bid));
            long queued = Math.max(0L, queuedByBuilding.getOrDefault(bid, 0L));

            GuiContext.set("state_buildings." + i + ".id", bid);

            // ✅ name via BuildingService (localisation), fallback = def.getName(), fallback = bid
            String name = BuildingService.getDisplayName(bid);
            if (name == null || name.isBlank()) {
                name = (def.getName() != null && !def.getName().isBlank()) ? def.getName() : bid;
            }
            GuiContext.set("state_buildings." + i + ".name", name);

            String icon = (def.getIcon() != null && !def.getIcon().isBlank())
                    ? def.getIcon()
                    : ("textures/icons/buildings/" + bid + ".png");
            if (icon.isBlank()) icon = UNKNOWN_ICON;

            GuiContext.set("state_buildings." + i + ".icon", icon);
            GuiContext.set("state_buildings." + i + ".built", String.valueOf(built));
            GuiContext.set("state_buildings." + i + ".queued", String.valueOf(queued));
        }
    }

    // =================================================
    // QUEUE HELPER (snapshotQueue)
    // =================================================
    private static Map<String, Long> computeQueuedByBuildingForState(State state) {

        if (state == null) return Collections.emptyMap();

        List<Integer> cantons = state.getCantons();
        if (cantons == null || cantons.isEmpty()) return Collections.emptyMap();

        Set<Integer> cantonSet = new HashSet<>(cantons);
        Map<String, Long> out = new HashMap<>();

        Map<Integer, Map<String, Integer>> q = ConstructionMode.snapshotQueue();
        if (q == null || q.isEmpty()) return out;

        for (var e : q.entrySet()) {
            Integer cantonId = e.getKey();
            if (cantonId == null || cantonId <= 0) continue;
            if (!cantonSet.contains(cantonId)) continue;

            Map<String, Integer> per = e.getValue();
            if (per == null || per.isEmpty()) continue;

            for (var b : per.entrySet()) {
                String bid = (b.getKey() == null) ? "" : b.getKey().trim();
                if (bid.isBlank()) continue;

                long add = (b.getValue() == null) ? 0L : Math.max(0L, b.getValue());
                if (add <= 0) continue;

                out.put(bid, out.getOrDefault(bid, 0L) + add);
            }
        }

        return out;
    }

    // =================================================
    // POP TYPES SAFE
    // =================================================
    @SuppressWarnings("unchecked")
    private static void injectPopTypesSafe(State state) {

        long pop = Math.max(0L, state.getPopulation());

        long retired = 0, disabled = 0, employed = 0, unemployed = 0, children = 0;

        try {
            Method m = state.getClass().getMethod("getPopulationTypePercentagesSafe");
            Object o = m.invoke(state);

            if (o instanceof Map<?, ?> raw) {
                Map<String, Integer> pct = new HashMap<>();
                for (var en : raw.entrySet()) {
                    if (en.getKey() == null) continue;
                    String k = en.getKey().toString();
                    int v = 0;
                    if (en.getValue() instanceof Number n) v = n.intValue();
                    pct.put(k, v);
                }

                int sum = 0;
                for (int v : pct.values()) sum += Math.max(0, v);
                if (sum <= 0) sum = 100;

                retired    = (pop * Math.max(0, pct.getOrDefault("retraites", pct.getOrDefault("retraités", 0)))) / sum;
                disabled   = (pop * Math.max(0, pct.getOrDefault("handicapes", pct.getOrDefault("handicapés", 0)))) / sum;
                employed   = (pop * Math.max(0, pct.getOrDefault("employes", pct.getOrDefault("employés", 0)))) / sum;
                unemployed = (pop * Math.max(0, pct.getOrDefault("sans-emploi", pct.getOrDefault("sans_emploi", 0)))) / sum;
                children   = (pop * Math.max(0, pct.getOrDefault("enfants", 0))) / sum;
            }

        } catch (Exception ignored) {
            // pas encore implémenté -> 0 OK
        }

        GuiContext.set("state_pop_retired", String.valueOf(retired));
        GuiContext.set("state_pop_disabled", String.valueOf(disabled));
        GuiContext.set("state_pop_employed", String.valueOf(employed));
        GuiContext.set("state_pop_unemployed", String.valueOf(unemployed));
        GuiContext.set("state_pop_children", String.valueOf(children));
    }

    // =================================================
    // CLAIMS
    // =================================================
    private static void injectClaims(String baseKey, List<String> claimIds) {

        if (claimIds == null || claimIds.isEmpty()) {
            GuiContext.set(baseKey + ".count", "0");
            return;
        }

        LinkedHashSet<String> uniq = new LinkedHashSet<>();
        for (String c : claimIds) {
            if (c != null && !c.isBlank()) uniq.add(c.trim());
        }

        List<String> list = new ArrayList<>(uniq);

        GuiContext.set(baseKey + ".count", String.valueOf(list.size()));

        for (int i = 0; i < list.size(); i++) {
            String cid = list.get(i);

            GuiContext.set(baseKey + "." + i + ".id", cid);
            GuiContext.set(baseKey + "." + i + ".flag", resolveFlagPath(cid));
            GuiContext.set(baseKey + "." + i + ".name", resolveCountryDisplayName(cid));
        }
    }

    private static String resolveCountryDisplayName(String countryId) {

        if (countryId == null || countryId.isBlank()) return "";

        String key = "country." + countryId;
        String tr = tryTranslate(key);
        if (tr != null && !tr.isBlank() && !tr.equals(key)) return tr;

        CountryData cd = CountryService.getById(countryId);
        if (cd != null && cd.getName() != null && !cd.getName().isBlank()) return cd.getName();

        return countryId;
    }

    private static String tryTranslate(String key) {
        if (key == null || key.isBlank()) return null;

        try {
            for (String m : new String[]{"tr", "translate", "t", "get"}) {
                try {
                    Method mm = TranslationManager.class.getMethod(m, String.class);
                    Object out = mm.invoke(null, key);
                    if (out instanceof String s) return s;
                } catch (NoSuchMethodException ignored) {}
            }
        } catch (Exception ignored) {}

        return null;
    }

    private static String resolveFlagPath(String countryId) {

        if (countryId == null || countryId.isBlank()) return "";

        CountryData data = CountryService.getById(countryId);
        if (data != null && data.getFlagPath() != null && !data.getFlagPath().isBlank()) {
            return data.getFlagPath();
        }

        return FLAG_FALLBACK_PREFIX + countryId + FLAG_FALLBACK_SUFFIX;
    }

    private static String safe(String s) {
        return (s == null) ? "" : s;
    }
}
