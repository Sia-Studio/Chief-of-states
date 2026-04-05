package fr.example.effects;

import java.util.List;

public final class EffectExecutor {

    private EffectExecutor() {}

    public static void execute(
            List<Effect> effects,
            EffectContext ctx
    ) {
        if (effects == null || effects.isEmpty()) {
            System.out.println("[EFFECT] No effects to execute");
            return;
        }

        System.out.println(
                "[EFFECT][CTX] country="
                        + (ctx.getCountry() != null)
                        + " politicalStats="
                        + (ctx.getPoliticalStats() != null)
        );

        for (Effect e : effects) {
            try {
                e.apply(ctx);
                System.out.println(
                        "[EFFECT] " + e.getClass().getSimpleName()
                );
            } catch (Exception ex) {
                System.err.println(
                        "[EFFECT][ERROR] "
                                + e.getClass().getSimpleName()
                );
                ex.printStackTrace();
            }
        }
    }
}
