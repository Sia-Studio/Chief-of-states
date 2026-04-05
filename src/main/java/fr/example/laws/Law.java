// file: src/main/java/fr/example/laws/Law.java
package fr.example.laws;

import fr.example.conditions.ConditionContext;
import fr.example.conditions.context.ConditionEvaluator;
import fr.example.conditions.context.PartyContext;

import java.util.Collections;
import java.util.Map;

public class Law {

    private final String id;
    private final String icon;

    private final boolean defaultYes;

    /**
     * LEGACY: ancien champ JSON "cost".
     * fallback si on_enact_cost absent
     */
    private final int costLegacy;

    /** durée promulgation */
    private final int daysToEnact;

    /** coûts */
    private final LawCost onClickCost;
    private final LawCost onEnactCost;

    private final Map<String, Object> conditions;
    private final Map<String, Object> effect;
    private final Map<String, Object> modifier;

    public Law(
            String id,
            String icon,
            boolean defaultYes,
            int costLegacy,
            int daysToEnact,
            long onClickInfluenceCost,
            long onClickApCost,
            long onEnactInfluenceCost,
            long onEnactApCost,
            Map<String, Object> conditions,
            Map<String, Object> effect,
            Map<String, Object> modifier
    ) {

        this.id = id;
        this.icon = icon;
        this.defaultYes = defaultYes;

        this.costLegacy = costLegacy;
        this.daysToEnact = Math.max(0, daysToEnact);

        this.onClickCost = new LawCost(onClickInfluenceCost, onClickApCost);

        long enactInfluence =
                onEnactInfluenceCost > 0
                        ? onEnactInfluenceCost
                        : costLegacy;

        this.onEnactCost =
                new LawCost(enactInfluence, onEnactApCost);

        this.conditions =
                (conditions == null)
                        ? Collections.emptyMap()
                        : conditions;

        this.effect =
                (effect == null)
                        ? Collections.emptyMap()
                        : effect;

        this.modifier =
                (modifier == null)
                        ? Collections.emptyMap()
                        : modifier;
    }

    // =================================================
    // GETTERS
    // =================================================

    public String getId() {
        return id;
    }

    public String getName() {
        return id;
    }

    public String getIcon() {
        return icon;
    }

    public boolean isDefaultYes() {
        return defaultYes;
    }

    public int getCost() {
        return costLegacy;
    }

    public int getDaysToEnact() {
        return daysToEnact;
    }

    // =================================================
    // COSTS
    // =================================================

    public LawCost getOnClickCost() {
        return onClickCost;
    }

    public LawCost getOnEnactCost() {
        return onEnactCost;
    }

    public long getOnClickInfluenceCost() {
        return onClickCost.getInfluenceCost();
    }

    public long getOnClickApCost() {
        return onClickCost.getApCost();
    }

    public long getOnEnactInfluenceCost() {
        return onEnactCost.getInfluenceCost();
    }

    public long getOnEnactApCost() {
        return onEnactCost.getApCost();
    }

    // =================================================
    // EFFECTS / MODIFIERS
    // =================================================

    public Map<String, Object> getEffect() {
        return effect;
    }

    public Map<String, Object> getModifier() {
        return modifier;
    }

    public Map<String, Object> getEffects() {
        return modifier;
    }

    // =================================================
    // CONDITIONS
    // =================================================

    public boolean conditionsMatch(
            ConditionContext ctx,
            PartyContext parties,
            ConditionEvaluator evaluator
    ) {
        if (conditions == null || conditions.isEmpty()) {
            return true;
        }
        return evaluator.matches(conditions, ctx, parties);
    }
}