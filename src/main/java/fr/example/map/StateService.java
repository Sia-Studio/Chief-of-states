// file: src/main/java/fr/example/map/StateService.java
package fr.example.map;

import fr.example.GameContext;
import fr.example.game.country.CountryRuntime;
import fr.example.game.state.StateRuntime;

import java.util.HashMap;
import java.util.Map;

/**
 * Service de lookup rapide :
 * cantonId -> StateRuntime
 *
 * Source de vérité gameplay pour owner.
 */
public final class StateService {

    private static final Map<Integer, StateRuntime> CANTON_TO_STATE =
            new HashMap<>();

    // 🔥 NOUVEAU : mapping direct fiable
    private static final Map<String, StateRuntime> STATE_ID_TO_RUNTIME =
            new HashMap<>();

    private StateService() {}

    // =================================================
    // INIT (à appeler UNE SEULE FOIS après chargement du monde)
    // =================================================
    public static void buildIndexFromWorld(Iterable<State> states) {

        CANTON_TO_STATE.clear();
        STATE_ID_TO_RUNTIME.clear();

        if (states == null) {
            System.out.println("[STATE_SERVICE] states=null");
            return;
        }

        int indexed = 0;
        int missingRuntime = 0;

        // =================================================
        // 🔥 STEP 1 — indexer TOUS les StateRuntime
        // =================================================
        for (CountryRuntime c : GameContext.getWorld().getCountries()) {

            if (c == null) continue;

            for (StateRuntime sr : c.getStates()) {
                if (sr == null || sr.getState() == null) continue;

                STATE_ID_TO_RUNTIME.put(
                        sr.getState().getId(),
                        sr
                );
            }
        }

        // =================================================
        // 🔥 STEP 2 — relier les States du World
        // =================================================
        for (State s : states) {
            if (s == null) continue;

            StateRuntime runtime =
                    STATE_ID_TO_RUNTIME.get(s.getId());

            if (runtime == null) {
                System.out.println("[STATE_SERVICE] missing runtime for state=" + s.getId());
                missingRuntime++;
                continue;
            }

            for (int canton : s.getCantons()) {

                if (!CANTON_TO_STATE.containsKey(canton)) {
                    indexed++;
                }

                CANTON_TO_STATE.put(canton, runtime);
            }
        }

        System.out.println("[STATE_SERVICE] indexed cantons=" + indexed
                + " | missingRuntime=" + missingRuntime
                + " | totalMapSize=" + CANTON_TO_STATE.size());
    }

    // =================================================
    // API
    // =================================================
    public static StateRuntime getStateOfCanton(int cantonId) {
        return CANTON_TO_STATE.get(cantonId);
    }

    public static CountryRuntime getCountryOfCanton(int cantonId) {

        StateRuntime s = getStateOfCanton(cantonId);

        if (s != null) return s.getOwner();

        // 🔥 DEBUG (ne devrait plus arriver après fix)
        System.out.println("[STATE_SERVICE] canton NOT FOUND = " + cantonId);

        return null;
    }

    // =================================================
    // DEBUG UTILS
    // =================================================
    public static boolean isCantonIndexed(int cantonId) {
        return CANTON_TO_STATE.containsKey(cantonId);
    }

    public static int getIndexedCount() {
        return CANTON_TO_STATE.size();
    }
}