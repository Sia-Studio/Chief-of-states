// file: src/main/java/fr/example/effects/CompositeEffect.java
package fr.example.effects;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * CompositeEffect
 *
 * Exécute une liste d'effets dans l'ordre.
 * Sert de conteneur pour:
 * - immediate d'events
 * - option d'events
 * - blocs "then" / "else" / "else_if"
 * - futurs blocs HOI4-like
 */
public final class CompositeEffect implements Effect {

    private final List<Effect> effects = new ArrayList<>();

    public CompositeEffect() {
    }

    public CompositeEffect(List<Effect> effects) {
        if (effects != null) {
            for (Effect e : effects) {
                if (e != null) this.effects.add(e);
            }
        }
    }

    public void add(Effect effect) {
        if (effect != null) {
            effects.add(effect);
        }
    }

    public List<Effect> getEffects() {
        return Collections.unmodifiableList(effects);
    }

    public boolean isEmpty() {
        return effects.isEmpty();
    }

    @Override
    public void apply(EffectContext ctx) {
        for (Effect e : effects) {
            if (e == null) continue;
            e.apply(ctx);
        }
    }
}