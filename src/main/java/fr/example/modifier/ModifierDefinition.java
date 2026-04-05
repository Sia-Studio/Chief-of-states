package fr.example.modifier;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class ModifierDefinition {

    private final String id;
    private final Map<String, Double> effects = new HashMap<>();

    public ModifierDefinition(String id) {
        this.id = id;
    }

    public void addEffect(String key, double value) {
        effects.put(key, value);
    }

    public Map<String, Double> getEffects() {
        return Collections.unmodifiableMap(effects);
    }

    public String getId() {
        return id;
    }
}
