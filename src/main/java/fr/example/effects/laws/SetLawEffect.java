// file: src/main/java/fr/example/effects/laws/SetLawEffect.java
package fr.example.effects.laws;

import fr.example.GameContext;
import fr.example.conditions.ConditionContext;
import fr.example.conditions.context.ConditionEvaluator;
import fr.example.conditions.context.PartyContext;
import fr.example.effects.Effect;
import fr.example.effects.EffectContext;
import fr.example.game.country.CountryRuntime;
import fr.example.laws.LawService;

/**
 * SetLawEffect — promulgue/applique une loi directement.
 *
 * Usage events / décisions:
 * - slotId: ex "representation", "executive", "suffrage_type", "party_plurality", "taxation", ...
 * - lawId:  id de la loi dans le slot (ex "monarchy", "absolute", "direct", "one_party")
 *
 * ignoreCost:
 * - true: effet script (pas de coût)
 * - false: si tu veux appliquer des règles de coût plus tard
 */
public final class SetLawEffect implements Effect {

    private final String slotId;
    private final String lawId;
    private final boolean ignoreCost;

    public SetLawEffect(String slotId, String lawId) {
        this(slotId, lawId, true);
    }

    public SetLawEffect(String slotId, String lawId, boolean ignoreCost) {
        this.slotId = (slotId == null) ? null : slotId.trim();
        this.lawId = (lawId == null) ? null : lawId.trim();
        this.ignoreCost = ignoreCost;
    }

    @Override
    public void apply(EffectContext ctx) {

        if (ctx == null) {
            System.err.println("[EFFECT][SET_LAW] ctx null");
            return;
        }

        CountryRuntime country = ctx.getCountry();
        if (country == null) {
            System.err.println("[EFFECT][SET_LAW] country null");
            return;
        }

        if (slotId == null || slotId.isBlank() || lawId == null || lawId.isBlank()) {
            System.err.println("[EFFECT][SET_LAW] invalid slotId/lawId");
            return;
        }

        // On prend les singletons runtime (comme LawService.applyLaw le fait)
        ConditionContext condCtx = GameContext.getConditionContextOrNull();
        PartyContext parties = country.getPartyContext();
        ConditionEvaluator evaluator = GameContext.getConditionEvaluatorOrNull();

        // Si tu n'as pas encore ces getters dans GameContext,
        // LawService.applyLawById(...) gère aussi le cas ctx/evaluator null.
        boolean ok = LawService.applyLawById(
                country,
                slotId,
                lawId,
                condCtx,
                parties,
                evaluator,
                ignoreCost
        );

        System.out.println("[EFFECT][SET_LAW] "
                + (ok ? "OK" : "FAIL")
                + " country=" + country.getId()
                + " slot=" + slotId
                + " law=" + lawId
                + " ignoreCost=" + ignoreCost);
    }
}