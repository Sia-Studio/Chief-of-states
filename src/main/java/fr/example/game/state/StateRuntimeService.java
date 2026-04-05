// file: src/main/java/fr/example/game/state/StateRuntimeService.java
package fr.example.game.state;

import fr.example.game.country.CountryRuntime;
import fr.example.map.State;

import java.util.HashMap;
import java.util.Map;

public final class StateRuntimeService {

    private static final Map<String, StateRuntime> BY_STATE_ID = new HashMap<>();
    private static final Map<Integer, StateRuntime> BY_CANTON = new HashMap<>();

    private StateRuntimeService() {}

    // =================================================
    // BUILD (CRITIQUE)
    // =================================================
    public static void buildAll(
            Map<String, State> states,
            Map<String, CountryRuntime> countries
    ) {
        BY_STATE_ID.clear();
        BY_CANTON.clear();

        int created = 0;
        int cantons = 0;

        for (State s : states.values()) {

            CountryRuntime owner = null;

            if (s.getOwner() != null) {
                owner = countries.get(s.getOwner());
            }

            // ✅ TOUJOURS créer le runtime
            StateRuntime rt = new StateRuntime(s, owner);
            BY_STATE_ID.put(s.getId(), rt);
            created++;

            // ✅ INDEX CANTONS
            if (s.getCantons() != null) {
                for (Integer c : s.getCantons()) {
                    if (c != null) {
                        BY_CANTON.put(c, rt);
                        cantons++;
                    }
                }
            }
        }

        System.out.println("[STATE_RUNTIME] created=" + created
                + " | indexedCantons=" + cantons);
    }

    // =================================================
    // GET
    // =================================================
    public static StateRuntime getByStateId(String id) {
        return BY_STATE_ID.get(id);
    }

    public static StateRuntime getByCanton(int canton) {
        return BY_CANTON.get(canton);
    }

    public static Map<String, StateRuntime> getAll() {
        return BY_STATE_ID;
    }
}