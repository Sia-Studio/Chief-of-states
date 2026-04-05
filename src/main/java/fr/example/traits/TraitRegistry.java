package fr.example.traits;

import java.util.*;

public final class TraitRegistry {

    private static final Map<String, TraitDefinition> TRAITS = new HashMap<>();

    private TraitRegistry() {}

    public static void clear() {
        TRAITS.clear();
    }

    public static void register(TraitDefinition def) {
        if (def == null) return;
        if (def.getId() == null || def.getId().isBlank()) return;
        TRAITS.put(def.getId(), def);
    }

    public static TraitDefinition get(String id) {
        if (id == null || id.isBlank()) return null;
        return TRAITS.get(id);
    }

    public static boolean has(String id) {
        return id != null && TRAITS.containsKey(id);
    }

    public static Map<String, TraitDefinition> snapshot() {
        return Collections.unmodifiableMap(TRAITS);
    }

    /** true si a et b sont opposés (dans un sens ou l’autre) */
    public static boolean areOpposites(String a, String b) {
        if (a == null || b == null) return false;
        TraitDefinition ta = get(a);
        TraitDefinition tb = get(b);
        if (ta == null || tb == null) return false;
        return ta.isOppositeOf(b) || tb.isOppositeOf(a);
    }

    /**
     * Rend les oppositions symétriques et log les références inconnues.
     * À appeler après TraitLoader.loadAll().
     */
    public static void validateOpposites() {

        for (TraitDefinition t : TRAITS.values()) {
            for (String opp : t.getOpposites()) {

                TraitDefinition other = TRAITS.get(opp);
                if (other == null) {
                    System.out.println("[TRAITS][WARN] Opposite not found: " + t.getId() + " -> " + opp);
                    continue;
                }

                // force symétrie
                if (!other.isOppositeOf(t.getId())) {
                    other.addOpposite(t.getId());
                }
            }
        }

        System.out.println("[TRAITS][OPPOSITES] validation done");
    }
}
