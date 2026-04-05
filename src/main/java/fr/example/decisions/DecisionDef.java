package fr.example.decisions;

import fr.example.conditions.ConditionNode;
import fr.example.effects.Effect;
import fr.example.effects.cost.Cost;
import fr.example.game.country.CountryRuntime;

import java.util.List;

public final class DecisionDef {

    public final String id;
    public final String category;
    public final Cost cost;
    public final ConditionNode visible;
    public final ConditionNode allow;
    public final List<Effect> effects;
    public final int cooldownDays;
    public final boolean once;

    public DecisionDef(
            String id,
            String category,
            Cost cost,
            ConditionNode visible,
            ConditionNode allow,
            List<Effect> effects,
            int cooldownDays,
            boolean once
    ) {
        this.id = id;
        this.category = category;
        this.cost = cost;
        this.visible = visible;
        this.allow = allow;
        this.effects = effects;
        this.cooldownDays = cooldownDays;
        this.once = once;
    }

    public boolean isAvailable(CountryRuntime country) {
        if (allow != null && !allow.evaluate(null)) return false;
        if (cost != null && !cost.canPay(country)) return false;
        return true;
    }
}
