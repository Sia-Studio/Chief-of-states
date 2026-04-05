// file: src/main/java/fr/example/map/cantons/CantonDistributionEntry.java
package fr.example.map.cantons;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * CantonDistributionEntry
 * - resources: gisements / production potentielle locale
 * - buildings: levels locaux
 */
public class CantonDistributionEntry {

    private Map<String, Long> resources = new HashMap<>();
    private Map<String, Long> buildings = new HashMap<>();

    public Map<String, Long> getResources() {
        return resources == null ? Collections.emptyMap() : resources;
    }

    public void setResources(Map<String, Long> resources) {
        this.resources = (resources != null) ? new HashMap<>(resources) : new HashMap<>();
    }

    // dans CantonDistributionEntry
    private int cantonId;

    public int getCantonId() { return cantonId; }
    public void setCantonId(int cantonId) { this.cantonId = cantonId; }

    /** ✅ mutable interne pour runtime write */
    public Map<String, Long> getBuildingsMutable() {
        if (buildings == null) buildings = new HashMap<>();
        return buildings;
    }


    public Map<String, Long> getBuildings() {
        return buildings == null ? Collections.emptyMap() : buildings;
    }

    public void setBuildings(Map<String, Long> buildings) {
        this.buildings = (buildings != null) ? new HashMap<>(buildings) : new HashMap<>();
    }
}
