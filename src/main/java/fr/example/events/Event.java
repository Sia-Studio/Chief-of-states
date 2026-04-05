package fr.example.events;

import fr.example.effects.Effect;
import fr.example.conditions.ConditionContext;

import java.util.*;

public final class Event {

    private final String id;

    private EventTrigger trigger;

    // Effets immédiats (country scope)
    private final List<Effect> immediateEffects = new ArrayList<>();

    // Effets par état : state_id -> effects
    private final Map<String, List<Effect>> stateEffects =
            new LinkedHashMap<>();

    // Options
    private final List<EventOption> options = new ArrayList<>();

    public Event(String id) {
        this.id = id;
    }

    // =========================
    // ID
    // =========================

    public String getId() {
        return id;
    }

    // =========================
    // TRIGGER
    // =========================

    public void setTrigger(EventTrigger trigger) {
        this.trigger = trigger;
    }

    public boolean canFire(ConditionContext ctx) {
        return trigger == null || trigger.evaluate(ctx);
    }

    // =========================
    // IMMEDIATE EFFECTS
    // =========================

    public void addImmediateEffect(Effect e) {
        immediateEffects.add(e);
    }

    public List<Effect> getImmediateEffects() {
        return immediateEffects;
    }

    // =========================
    // STATE EFFECTS
    // =========================

    public void addStateEffect(String stateId, Effect effect) {
        stateEffects
                .computeIfAbsent(
                        stateId,
                        k -> new ArrayList<>()
                )
                .add(effect);
    }

    public Map<String, List<Effect>> getStateEffects() {
        return stateEffects;
    }

    // =========================
    // OPTIONS
    // =========================

    public void addOption(EventOption option) {
        options.add(option);
    }

    public List<EventOption> getOptions() {
        return options;
    }

    public boolean hasOptions() {
        return !options.isEmpty();
    }
}
