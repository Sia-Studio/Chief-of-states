// file: src/main/java/fr/example/coalitions/CoalitionDef.java
package fr.example.coalitions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public final class CoalitionDef {

    private String id;

    // "yes"/"no" ou "true"/"false"
    private String generic;

    private List<String> allowed;
    private Map<String, Object> conditions;

    private List<String> ideologies;

    // and / or / at_least
    private String ideology_mode;

    // si mode = at_least
    private int ideology_at_least = 2;

    // minimum de partis dans la coalition
    private int min_parties = 2;

    public CoalitionDef() {}

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getGeneric() {
        return generic;
    }

    public void setGeneric(String generic) {
        this.generic = generic;
    }

    public boolean isGeneric() {
        if (generic == null) return false;
        return "yes".equalsIgnoreCase(generic)
                || "true".equalsIgnoreCase(generic)
                || "1".equalsIgnoreCase(generic);
    }

    public List<String> getAllowed() {
        if (allowed == null) return Collections.emptyList();
        return Collections.unmodifiableList(allowed);
    }

    public void setAllowed(List<String> allowed) {
        this.allowed = allowed;
    }

    public Map<String, Object> getConditions() {
        return conditions;
    }

    public void setConditions(Map<String, Object> conditions) {
        this.conditions = conditions;
    }

    public List<String> getIdeologies() {
        List<String> out = new ArrayList<>();
        if (ideologies != null) {
            for (String s : ideologies) {
                if (s != null && !s.isBlank() && !out.contains(s)) {
                    out.add(s);
                }
            }
        }
        return Collections.unmodifiableList(out);
    }

    public void setIdeologies(List<String> ideologies) {
        this.ideologies = ideologies;
    }

    public String getIdeologyMode() {
        if (ideology_mode == null || ideology_mode.isBlank()) return "or";
        return ideology_mode.trim().toLowerCase();
    }

    public void setIdeology_mode(String ideology_mode) {
        this.ideology_mode = ideology_mode;
    }

    public int getIdeologyAtLeast() {
        return Math.max(1, ideology_at_least);
    }

    public void setIdeology_at_least(int ideology_at_least) {
        this.ideology_at_least = ideology_at_least;
    }

    public int getMinParties() {
        return Math.max(2, min_parties);
    }

    public void setMin_parties(int min_parties) {
        this.min_parties = min_parties;
    }
}