package fr.example.effects.politics;

import fr.example.effects.Effect;
import fr.example.effects.EffectContext;
import fr.example.game.politics.PoliticalStats;

public abstract class PoliticalEffect implements Effect {

    protected PoliticalStats stats(EffectContext ctx) {
        return ctx.getWorld().getPoliticalStats();
    }
}
