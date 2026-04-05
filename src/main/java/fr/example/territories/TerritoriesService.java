// file: src/main/java/fr/example/territories/TerritoriesService.java
package fr.example.territories;

import fr.example.GameContext;
import fr.example.map.MapRenderInvalidation;
import fr.example.map.State;

import java.util.*;

public final class TerritoriesService {

    private TerritoriesService() {}

    // =================================================
    // ✅ STATES SOURCE (BIND FROM MAPPANEL)
    // =================================================
    private static volatile Map<String, State> boundStates;

    public static void bindStatesMap(Map<String, State> states) {
        boundStates = states;
        System.out.println("[TERRITORIES][BIND] statesMap bound=" + (states == null ? 0 : states.size()));
    }

    // =================================================
    // HELPERS
    // =================================================
    public static boolean canUse() { return TerritorySelection.count() > 0; }
    public static boolean canUseCreateState() { return TerritorySelection.count() > 0; }
    public static boolean canUseMerge() { return TerritorySelection.count() > 0; }

    // =================================================
    // API
    // =================================================

    public static void mergeSelectionIntoState(String targetStateId) {

        if (targetStateId == null || targetStateId.isBlank()) {
            System.out.println("[TERRITORIES][MERGE] targetStateId null");
            return;
        }

        Map<String, State> states = resolveStatesMap();
        if (states == null || states.isEmpty()) {
            System.out.println("[TERRITORIES][MERGE] states map not found/empty");
            return;
        }

        String playerId = getPlayerIdSafe();
        if (playerId == null || playerId.isBlank()) {
            System.out.println("[TERRITORIES][MERGE] playerId null => abort");
            return;
        }

        State target = states.get(targetStateId);
        if (target == null) {
            System.out.println("[TERRITORIES][MERGE] target state not found: " + targetStateId);
            return;
        }
        if (target.isOcean()) {
            System.out.println("[TERRITORIES][MERGE] target is ocean => abort: " + targetStateId);
            return;
        }

        // ✅ SECURITY: cible doit être à nous
        if (!playerId.equalsIgnoreCase(safe(target.getOwner()))) {
            System.out.println("[TERRITORIES][MERGE] target not owned by player => abort target=" + targetStateId
                    + " owner=" + target.getOwner() + " player=" + playerId);
            return;
        }

        Set<Integer> selected = TerritorySelection.snapshot();
        if (selected.isEmpty()) {
            System.out.println("[TERRITORIES][MERGE] selection empty");
            return;
        }

        // Cantons déjà dans target => ignore
        Set<Integer> targetCantons = new LinkedHashSet<>(safeList(target.getCantons()));

        // cantonId -> sourceState (seulement si source owned par player)
        Map<Integer, State> sources = new LinkedHashMap<>();
        for (Integer cId : selected) {
            if (cId == null || cId <= 0) continue;
            if (targetCantons.contains(cId)) continue;

            State src = findStateContainingCanton(states.values(), cId);
            if (src == null) continue;
            if (src.isOcean()) continue;
            if (src == target) continue;

            // ✅ SECURITY: source doit être à nous
            if (!playerId.equalsIgnoreCase(safe(src.getOwner()))) {
                // on ignore ce canton (ou tu peux "abort" si tu préfères)
                continue;
            }

            sources.put(cId, src);
        }

        if (sources.isEmpty()) {
            System.out.println("[TERRITORIES][MERGE] nothing to merge (after ownership filter)");
            TerritorySelection.clear();
            return;
        }

        // 1) retirer des sources
        int removed = 0;
        Map<String, Integer> removedPerState = new HashMap<>();
        Set<String> dirtyStateIds = new LinkedHashSet<>();

        for (var e : sources.entrySet()) {
            int cantonId = e.getKey();
            State src = e.getValue();
            if (src == null) continue;

            List<Integer> srcCantons = safeList(src.getCantons());
            boolean did = srcCantons.removeIf(v -> v != null && v == cantonId);
            if (did) {
                removed++;
                removedPerState.merge(src.getId(), 1, Integer::sum);
                dirtyStateIds.add(src.getId());
            }

            src.setCantons(srcCantons);
        }

        // 2) ajouter au target
        int added = 0;
        for (Integer cantonId : sources.keySet()) {
            if (cantonId == null || cantonId <= 0) continue;
            if (targetCantons.add(cantonId)) added++;
        }
        target.setCantons(new ArrayList<>(targetCantons));
        dirtyStateIds.add(target.getId());

        // 3) clear selection
        TerritorySelection.clear();

        // 4) ✅ PERF: invalidation partielle (pas ALL)
        // NB: si ton rendu ne dépend que de ownerColors, ici owner ne change pas => tu peux même ne rien invalider.
        for (String sid : dirtyStateIds) {
            MapRenderInvalidation.invalidateStatePolitical(sid);
        }

        System.out.println("[TERRITORIES][MERGE] target=" + targetStateId
                + " moved=" + added
                + " removedFromSources=" + removed
                + " sources=" + removedPerState);
    }

    public static void createNewStateFromSelection() {

        Map<String, State> states = resolveStatesMap();
        if (states == null || states.isEmpty()) {
            System.out.println("[TERRITORIES][SPLIT] states map not found/empty");
            return;
        }

        String playerId = getPlayerIdSafe();
        if (playerId == null || playerId.isBlank()) {
            System.out.println("[TERRITORIES][SPLIT] playerId null => abort");
            return;
        }

        Set<Integer> selected = TerritorySelection.snapshot();
        if (selected.isEmpty()) {
            System.out.println("[TERRITORIES][SPLIT] selection empty");
            return;
        }

        // cantonId -> sourceState (seulement si owned par player)
        Map<Integer, State> sources = new LinkedHashMap<>();
        for (Integer cId : selected) {
            if (cId == null || cId <= 0) continue;

            State src = findStateContainingCanton(states.values(), cId);
            if (src == null) continue;
            if (src.isOcean()) continue;

            // ✅ SECURITY: source doit être à nous
            if (!playerId.equalsIgnoreCase(safe(src.getOwner()))) {
                continue; // ignore
            }

            sources.put(cId, src);
        }

        if (sources.isEmpty()) {
            System.out.println("[TERRITORIES][SPLIT] nothing movable (after ownership filter)");
            TerritorySelection.clear();
            return;
        }

        // 1) enlever des sources
        Map<String, Integer> removedPerState = new HashMap<>();
        int removed = 0;
        Set<String> dirtyStateIds = new LinkedHashSet<>();

        for (var e : sources.entrySet()) {
            int cantonId = e.getKey();
            State src = e.getValue();
            if (src == null) continue;

            List<Integer> srcCantons = safeList(src.getCantons());
            boolean did = srcCantons.removeIf(v -> v != null && v == cantonId);
            if (did) {
                removed++;
                removedPerState.merge(src.getId(), 1, Integer::sum);
                dirtyStateIds.add(src.getId());
            }
            src.setCantons(srcCantons);
        }

        // 2) créer nouvel état (owner = player)
        String newId = generateNewStateId(states);
        State ns = new State();
        ns.setId(newId);
        ns.setOwner(playerId);
        ns.setType("land");
        ns.setCantons(new ArrayList<>(sources.keySet()));
        ns.setLegitimateClaim(Collections.emptyList());
        ns.setFragileClaim(Collections.emptyList());

        states.put(newId, ns);
        dirtyStateIds.add(newId);

        // 3) clear + invalidation partielle
        TerritorySelection.clear();

        // ✅ PERF: pas de ALL
        for (String sid : dirtyStateIds) {
            MapRenderInvalidation.invalidateStatePolitical(sid);
        }

        System.out.println("[TERRITORIES][SPLIT] created=" + newId
                + " owner=" + playerId
                + " cantons=" + ns.getCantons().size()
                + " removedFromSources=" + removed
                + " sources=" + removedPerState);
    }

    // =================================================
    // INTERNALS
    // =================================================
    private static Map<String, State> resolveStatesMap() {
        return boundStates;
    }

    private static State findStateContainingCanton(Collection<State> states, int cantonId) {
        if (states == null) return null;
        for (State s : states) {
            if (s == null) continue;
            List<Integer> cantons = s.getCantons();
            if (cantons == null || cantons.isEmpty()) continue;
            for (Integer c : cantons) {
                if (c != null && c == cantonId) return s;
            }
        }
        return null;
    }

    private static List<Integer> safeList(List<Integer> in) {
        if (in == null) return new ArrayList<>();
        return new ArrayList<>(in);
    }

    private static String generateNewStateId(Map<String, State> states) {
        int i = 1;
        while (i < 1_000_000) {
            String id = "S" + String.format(Locale.ROOT, "%05d", i);
            if (!states.containsKey(id)) return id;
            i++;
        }
        return "S" + System.currentTimeMillis();
    }

    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }

    private static String getPlayerIdSafe() {
        try {
            var pc = GameContext.getPlayerCountryOrNull();
            if (pc != null && pc.getData() != null) {
                String id = pc.getData().getId();
                if (id != null && !id.isBlank()) return id;
            }
        } catch (Throwable ignored) {}
        return null;
    }
}
