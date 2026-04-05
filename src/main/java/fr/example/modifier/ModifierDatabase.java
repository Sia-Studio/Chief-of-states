package fr.example.modifier;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public final class ModifierDatabase {

    private static final Map<String, ModifierDefinition> DEFINITIONS = new HashMap<>();

    private ModifierDatabase() {}

    public static void register(ModifierDefinition def) {
        if (def == null || def.getId() == null || def.getId().isBlank()) return;
        DEFINITIONS.put(def.getId(), def);
    }

    public static ModifierDefinition get(String id) {
        return DEFINITIONS.get(id);
    }

    public static boolean has(String id) {
        return DEFINITIONS.containsKey(id);
    }

    public static Map<String, ModifierDefinition> snapshot() {
        return Collections.unmodifiableMap(DEFINITIONS);
    }

    public static void clear() {
        DEFINITIONS.clear();
    }
}
