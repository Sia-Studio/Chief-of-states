package fr.example.map.cantons;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Wrapper JSON :
 * {
 *   "cantons": {
 *     "1": { "resources": {...}, "buildings": {...} },
 *     "2": { ... }
 *   }
 * }
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public final class CantonDistributionFile {

    /** key = cantonId sous forme string dans le JSON */
    private Map<String, CantonDistributionEntry> cantons = new LinkedHashMap<>();

    public Map<String, CantonDistributionEntry> getCantons() {
        return cantons == null ? Collections.emptyMap() : cantons;
    }

    public void setCantons(Map<String, CantonDistributionEntry> cantons) {
        this.cantons = (cantons != null) ? cantons : new LinkedHashMap<>();
    }
}
