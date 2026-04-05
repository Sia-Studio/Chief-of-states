package fr.example.gui.territories;

import fr.example.map.State;

import java.util.*;

/**
 * Bridge minimal : MapPanel bind ici la map des states runtime
 * pour que le GUI territories puisse les afficher.
 *
 * (Additif, ne touche pas aux règles GUI/carte.)
 */
public final class TerritoriesRuntimeAccess {

    private TerritoriesRuntimeAccess() {}

    private static Map<String, State> states = null;

    public static void bindStates(Map<String, State> runtimeStates) {
        states = runtimeStates;
    }

    public static List<State> getStatesSortedNonOcean() {

        if (states == null || states.isEmpty()) return Collections.emptyList();

        List<State> out = new ArrayList<>();
        for (State s : states.values()) {
            if (s == null) continue;
            if (s.isOcean()) continue;
            out.add(s);
        }

        out.sort(Comparator.comparing(State::getId, Comparator.nullsLast(String::compareTo)));
        return out;
    }
}
