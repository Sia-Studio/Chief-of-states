package fr.example.effects.impl;

import fr.example.effects.Effect;
import fr.example.effects.EffectContext;
import fr.example.nationalsituation.NationalSituationService;

public final class RemoveNationalSituationEffect implements Effect {

    private final String situationId;

    public RemoveNationalSituationEffect(String situationId) {
        this.situationId = situationId;
    }

    @Override
    public void apply(EffectContext ctx) {
        if (ctx == null || ctx.getCountry() == null) return;

        NationalSituationService.remove(ctx.getCountry(), situationId);
    }
}
