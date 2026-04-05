package fr.example.events;

import fr.example.GameContext;
import fr.example.effects.Effect;
import fr.example.effects.EffectContext;
import fr.example.effects.EffectExecutor;
import fr.example.map.State;

import java.util.List;

public final class EventExecutor {

    private EventExecutor() {}

    /**
     * Exécute un event sans scope état
     */
    public static void execute(
            List<Effect> effects
    ) {
        EffectContext ctx = new EffectContext(
                GameContext.getWorld(),
                GameContext.getPlayerCountry(),
                null
        );

        EffectExecutor.execute(effects, ctx);
    }

    /**
     * Exécute un event dans un scope état
     */
    public static void execute(
            List<Effect> effects,
            State state
    ) {
        EffectContext ctx = new EffectContext(
                GameContext.getWorld(),
                GameContext.getPlayerCountry(),
                state
        );

        EffectExecutor.execute(effects, ctx);
    }
}
