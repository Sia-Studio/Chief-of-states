package fr.example.ministry;

import fr.example.characters.CharacterData;

/**
 * Un slot de ministère : soit vide, soit occupé par un advisor.
 */
public final class MinistrySlot {

    private final MinistryType type;
    private CharacterData advisor; // null => vide

    public MinistrySlot(MinistryType type) {
        this.type = type;
    }

    public MinistryType getType() {
        return type;
    }

    public boolean isEmpty() {
        return advisor == null;
    }

    public CharacterData getAdvisor() {
        return advisor;
    }

    public void setAdvisor(CharacterData advisor) {
        this.advisor = advisor;
    }

    public void clear() {
        this.advisor = null;
    }
}
