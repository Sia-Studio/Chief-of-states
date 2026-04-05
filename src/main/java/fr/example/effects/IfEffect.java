// file: src/main/java/fr/example/effects/IfEffect.java
package fr.example.effects;

import fr.example.GameContext;
import fr.example.conditions.ConditionContext;
import fr.example.conditions.context.ConditionEvaluator;
import fr.example.conditions.context.PartyContext;
import fr.example.game.country.CountryRuntime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * IfEffect — support HOI4-like:
 *
 * if = {
 *   limit = { ... }
 *   effect1 = ...
 *   effect2 = ...
 * }
 * else_if = {
 *   limit = { ... }
 *   effectX = ...
 * }
 * else = {
 *   effectY = ...
 * }
 *
 * Règle:
 * - si limit du if est vraie -> exécute thenEffect
 * - sinon teste les else_if dans l'ordre
 * - sinon exécute elseEffect si présent
 */
public final class IfEffect implements Effect {

    private final Map<String, Object> limit;
    private final Effect thenEffect;
    private final List<ElseIfBranch> elseIfBranches;
    private final Effect elseEffect;

    public IfEffect(
            Map<String, Object> limit,
            Effect thenEffect,
            List<ElseIfBranch> elseIfBranches,
            Effect elseEffect
    ) {
        this.limit = (limit == null) ? Collections.emptyMap() : limit;
        this.thenEffect = thenEffect;
        this.elseIfBranches = (elseIfBranches == null)
                ? new ArrayList<>()
                : new ArrayList<>(elseIfBranches);
        this.elseEffect = elseEffect;
    }

    @Override
    public void apply(EffectContext ctx) {

        if (ctx == null) {
            System.err.println("[EFFECT][IF] ctx null");
            return;
        }

        ConditionEvaluator evaluator = GameContext.getConditionEvaluatorOrNull();
        ConditionContext condCtx = GameContext.getConditionContextOrNull();

        if (evaluator == null || condCtx == null) {
            System.err.println("[EFFECT][IF] evaluator/condCtx null");
            return;
        }

        PartyContext parties = resolveParties(ctx, condCtx);

        if (evaluator.matches(limit, condCtx, parties)) {
            if (thenEffect != null) {
                thenEffect.apply(ctx);
            }
            return;
        }

        for (ElseIfBranch b : elseIfBranches) {
            if (b == null) continue;

            Map<String, Object> elifLimit = b.getLimit();
            if (evaluator.matches(elifLimit, condCtx, parties)) {
                if (b.getEffect() != null) {
                    b.getEffect().apply(ctx);
                }
                return;
            }
        }

        if (elseEffect != null) {
            elseEffect.apply(ctx);
        }
    }

    private PartyContext resolveParties(EffectContext effectCtx, ConditionContext condCtx) {

        CountryRuntime country = effectCtx.getCountry();
        if (country != null && country.getPartyContext() != null) {
            return country.getPartyContext();
        }

        if (condCtx.parties() != null) {
            return condCtx.parties();
        }

        return new PartyContext();
    }
}