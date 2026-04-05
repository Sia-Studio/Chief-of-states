// file: src/main/java/fr/example/buildings/BuildingDef.java
package fr.example.buildings;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * BuildingDef — COS WM
 *
 * + time_to_build (jours) : demandé
 * + jobs : jobId -> count (par niveau)
 *
 * Rétro-compat:
 * - time_cost reste accepté
 * - setters snake_case pour Jackson + setters camelCase pour le code Java
 */
public final class BuildingDef {

    private String id;
    private String name;
    private String category;
    private String icon;

    // existants
    private int time_cost;
    private Map<String, Integer> resource_input;
    private Map<String, Integer> resource_output;
    private int pollution;
    private int radius;

    // ✅ nouveau demandé
    private int time_to_build;

    // ✅ nouveau: besoins en jobs (par niveau)
    private Map<String, Integer> jobs = new HashMap<>();

    public BuildingDef() {}

    public String getId() { return id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getIcon() { return icon; }

    public int getTimeCost() { return time_cost; }

    public Map<String, Integer> getResourceInput() { return resource_input; }
    public Map<String, Integer> getResourceOutput() { return resource_output; }

    public int getPollution() { return pollution; }
    public int getRadius() { return radius; }

    public int getTimeToBuildDays() {
        // priorité à time_to_build si défini, sinon fallback time_cost, sinon 7
        if (time_to_build > 0) return time_to_build;
        if (time_cost > 0) return time_cost;
        return 7;
    }

    public Map<String, Integer> getJobs() {
        if (jobs == null || jobs.isEmpty()) return Collections.emptyMap();
        return jobs;
    }

    // =================================================
    // SETTERS "CODE" (camelCase) ✅ utilisés par BuildingService
    // =================================================
    public void setId(String id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setCategory(String category) { this.category = category; }
    public void setIcon(String icon) { this.icon = icon; }

    public void setTimeCost(int v) { this.time_cost = Math.max(0, v); }

    public void setResourceInput(Map<String, Integer> m) { this.resource_input = m; }
    public void setResourceOutput(Map<String, Integer> m) { this.resource_output = m; }

    public void setPollution(int pollution) { this.pollution = pollution; }
    public void setRadius(int radius) { this.radius = radius; }

    public void setTimeToBuild(int v) { this.time_to_build = Math.max(0, v); }

    public void setJobs(Map<String, Integer> jobs) {
        this.jobs = (jobs == null) ? new HashMap<>() : new HashMap<>(jobs);
    }

    // =================================================
    // SETTERS Jackson (snake_case) ✅ rétro-compat JSON
    // =================================================
    public void setTime_cost(int v) { this.time_cost = Math.max(0, v); }
    public void setResource_input(Map<String, Integer> m) { this.resource_input = m; }
    public void setResource_output(Map<String, Integer> m) { this.resource_output = m; }
    public void setTime_to_build(int v) { this.time_to_build = Math.max(0, v); }
}
