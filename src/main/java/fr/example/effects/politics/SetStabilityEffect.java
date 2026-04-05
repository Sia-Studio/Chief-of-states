package fr.example.effects.politics;

import fr.example.effects.EffectContext;
import fr.example.effects.util.EffectClampUtil;

public final class SetStabilityEffect extends PoliticalEffect {

    private final float value;

    public SetStabilityEffect(float value) {
        this.value = value;
    }

    @Override
    public void apply(EffectContext ctx) {
        stats(ctx).setStability(
                EffectClampUtil.clampPercent(value)
        );
    }
}
