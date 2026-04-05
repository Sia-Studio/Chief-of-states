package fr.example.modifier;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** Déclare le mode de calcul pour chaque key. Fallback: ADD. */
public final class ModifierKeyRegistry {

    private static final Map<String, ModifierKeyMode> MODES = new HashMap<>();

    private ModifierKeyRegistry() {}

    public static void register(String key, ModifierKeyMode mode) {
        if (key == null || key.isBlank() || mode == null) return;
        MODES.put(key, mode);
    }

    public static ModifierKeyMode getMode(String key) {
        if (key == null || key.isBlank()) return ModifierKeyMode.ADD;
        return MODES.getOrDefault(key, ModifierKeyMode.ADD);
    }

    public static Map<String, ModifierKeyMode> snapshot() {
        return Collections.unmodifiableMap(MODES);
    }
}
