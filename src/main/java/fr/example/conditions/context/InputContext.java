package fr.example.conditions.context;

import java.util.HashSet;
import java.util.Set;

public class InputContext {

    private final Set<String> clickedButtons = new HashSet<>();
    private boolean flagClicked;
    private boolean stateClicked;

    // =========================
    // BUTTONS
    // =========================

    public void markButtonClicked(String id) {
        clickedButtons.add(id);
    }

    public boolean wasButtonClicked(String id) {
        return clickedButtons.contains(id);
    }

    /** HOI4-style input = consommé */
    public boolean input(String id) {
        if (clickedButtons.contains(id)) {
            clickedButtons.remove(id);
            return true;
        }
        return false;
    }

    public Set<String> consumeClickedButtons() {
        Set<String> out = new HashSet<>(clickedButtons);
        clickedButtons.clear();
        return out;
    }

    // =========================
    // FLAG / STATE
    // =========================

    public void setFlagClicked(boolean flagClicked) {
        this.flagClicked = flagClicked;
    }

    public boolean wasFlagClicked() {
        return flagClicked;
    }

    public void setStateClicked(boolean stateClicked) {
        this.stateClicked = stateClicked;
    }

    public boolean wasStateClicked() {
        return stateClicked;
    }

    public void reset() {
        clickedButtons.clear();
        flagClicked = false;
        stateClicked = false;
    }
}
