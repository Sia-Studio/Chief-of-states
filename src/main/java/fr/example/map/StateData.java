package fr.example.map;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;

public class StateData {

    private final String id;
    private final String type;

    private final int maxSlot;
    private final int population;

    private final Map<String, Integer> buildings;

    public StateData(
            String id,
            String type,
            int maxSlot,
            int population,
            Map<String, Integer> buildings
    ) {
        this.id = id;
        this.type = type;

        this.maxSlot = maxSlot;
        this.population = population;

        this.buildings = buildings != null
                ? buildings
                : Collections.emptyMap();
    }

    public boolean isOcean() {
        if (type == null) return false;
        String s = type.trim().toLowerCase(Locale.ROOT);
        return "ocean".equals(s) || "lake".equals(s);
    }

    public int getMaxSlot() {
        return isOcean() ? 0 : maxSlot;
    }

    public int getPopulation() {
        return isOcean() ? 0 : population;
    }

    public int getBuildingCount() {
        if (isOcean()) return 0;

        return buildings.values()
                .stream()
                .mapToInt(Integer::intValue)
                .sum();
    }

    public Map<String, Integer> getBuildings() {
        return isOcean()
                ? Collections.emptyMap()
                : buildings;
    }

    public String getId() {
        return id;
    }

    public String getType() {
        return type;
    }
}