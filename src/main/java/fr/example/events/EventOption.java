package fr.example.events;

import fr.example.effects.Effect;

import java.util.ArrayList;
import java.util.List;

public final class EventOption {

    private final String name;
    private final List<Effect> effects = new ArrayList<>();

    public EventOption(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void addEffect(Effect e) {
        effects.add(e);
    }

    public List<Effect> getEffects() {
        return effects;
    }
}
