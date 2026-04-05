// file: src/main/java/fr/example/coalitions/CoalitionRegistry.java
package fr.example.coalitions;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class CoalitionRegistry {

    private static final Map<String, CoalitionDef> STORE = new LinkedHashMap<>();

    private CoalitionRegistry() {}

    public static void registerAll(Iterable<CoalitionDef> defs) {
        STORE.clear();
        if (defs == null) return;

        for (CoalitionDef def : defs) {
            if (def == null || def.getId() == null || def.getId().isBlank()) continue;
            STORE.put(def.getId(), def);
        }
    }

    public static CoalitionDef get(String id) {
        if (id == null) return null;
        return STORE.get(id);
    }

    public static boolean exists(String id) {
        return STORE.containsKey(id);
    }

    public static Collection<CoalitionDef> getAll() {
        return Collections.unmodifiableCollection(new ArrayList<>(STORE.values()));
    }

    public static boolean isEmpty() {
        return STORE.isEmpty();
    }
}