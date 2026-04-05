// file: src/main/java/fr/example/map/mappanelgroup/MapGlintSystem.java
package fr.example.map.mappanelgroup;

import fr.example.map.State;

public final class MapGlintSystem {

    private State state;
    private Integer canton;

    private float time = 0f;

    // =================================================
    // API
    // =================================================
    public void setGlint(State state, Integer canton) {
        this.state = state;
        this.canton = canton;
        this.time = 0f;
    }

    public void clear() {
        state = null;
        canton = null;
        time = 0f;
    }

    public boolean hasGlint() {
        return state != null;
    }

    public State getState() {
        return state;
    }

    public Integer getCanton() {
        return canton;
    }

    /**
     * Tick + retourne l'alpha pulsé à utiliser pour le glint.
     */
    public float tickAndGetAlpha() {
        time += 0.05f;
        return (float) ((Math.sin(time) + 1.0) * 0.25f + 0.15f);
    }
}