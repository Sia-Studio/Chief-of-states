package fr.example.conditions.context;

import java.util.HashSet;
import java.util.Set;

public class CharacterContext {

    private final Set<String> activeCharacters = new HashSet<>();

    public void activate(String id) {
        activeCharacters.add(id);
    }

    public boolean hasCharacter(String id) {
        return activeCharacters.contains(id);
    }

    public void reset() {
        activeCharacters.clear();
    }
}
