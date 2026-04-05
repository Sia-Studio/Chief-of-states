// file: src/main/java/fr/example/effects/ElseIfBranch.java
package fr.example.effects;

import fr.example.conditions.ConditionContext;

import java.util.Collections;
import java.util.Map;

/**
 * ElseIfBranch
 *
 * Une branche "else_if":
 * - limit = conditions
 * - effect = effet à exécuter si limit == true
 */
public final class ElseIfBranch {

    private final Map<String, Object> limit;
    private final Effect effect;

    public ElseIfBranch(Map<String, Object> limit, Effect effect) {
        this.limit = (limit == null) ? Collections.emptyMap() : limit;
        this.effect = effect;
    }

    public Map<String, Object> getLimit() {
        return limit;
    }

    public Effect getEffect() {
        return effect;
    }
}