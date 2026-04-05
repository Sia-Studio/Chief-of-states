// file: src/main/java/fr/example/ideology/Ideology.java
package fr.example.ideology;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.Collections;
import java.util.Map;

/**
 * Idéologie politique (chargée depuis JSON).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class Ideology {

    private String name;

    // ✅ NEW: préférences de lois par slot
    // laws[slotId][lawId] = points
    private Map<String, Map<String, Integer>> laws;

    // Requis par Jackson
    public Ideology() {}

    // =========================
    // IDENTITÉ
    // =========================
    public String getId() { return name; }

    // =========================
    // GETTERS
    // =========================
    public String getName() { return name; }

    public Map<String, Map<String, Integer>> getLaws() {
        if (laws == null) return Collections.emptyMap();
        return laws;
    }
}