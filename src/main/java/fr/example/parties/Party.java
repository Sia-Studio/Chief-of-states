// file: src/main/java/fr/example/parties/Party.java
package fr.example.parties;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Party — Parti politique
 *
 * Compatible :
 * - ancien JSON : ideology
 * - nouveau JSON : ideologies[]
 */
public final class Party {

    private String id;
    private String color;
    private String icon;

    // ancien champ (compat)
    private String ideology;

    // nouveau champ
    private List<String> ideologies;

    // position politique (tri GUI)
    private int position;

    public Party() {}

    // =================================================
    // ID
    // =================================================

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    // =================================================
    // VISUEL
    // =================================================

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    // =================================================
    // IDEOLOGY (LEGACY)
    // =================================================

    /**
     * Idéologie principale (compatibilité ancienne API).
     */
    public String getIdeology() {

        if (ideology != null && !ideology.isBlank()) {
            return ideology;
        }

        List<String> all = getIdeologies();

        if (!all.isEmpty()) {
            return all.get(0);
        }

        return null;
    }

    public void setIdeology(String ideology) {
        this.ideology = ideology;
    }

    // =================================================
    // IDEOLOGIES (MULTI)
    // =================================================

    public List<String> getIdeologies() {

        List<String> out = new ArrayList<>();

        if (ideologies != null) {
            for (String s : ideologies) {
                if (s != null && !s.isBlank() && !out.contains(s)) {
                    out.add(s);
                }
            }
        }

        if (ideology != null && !ideology.isBlank()) {
            if (!out.contains(ideology)) {
                out.add(ideology);
            }
        }

        return Collections.unmodifiableList(out);
    }

    public void setIdeologies(List<String> ideologies) {
        this.ideologies = ideologies;
    }

    public boolean hasIdeology(String ideologyId) {

        if (ideologyId == null || ideologyId.isBlank()) {
            return false;
        }

        for (String s : getIdeologies()) {
            if (ideologyId.equalsIgnoreCase(s)) {
                return true;
            }
        }

        return false;
    }

    // =================================================
    // POSITION
    // =================================================

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
    }
}