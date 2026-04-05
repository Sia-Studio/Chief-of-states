package fr.example.effects.impl;

import fr.example.GameContext;
import fr.example.effects.Effect;
import fr.example.effects.EffectContext;

/**
 * Effet de test : active un filtre rouge plein écran.
 */
public final class RedScreenFilterEffect implements Effect {

    @Override
    public void apply(EffectContext ctx) {

        System.out.println(
                "[EFFECT] Red screen filter ENABLED"
        );

        GameContext.setFlag("debug_red_filter", true);
    }
}
