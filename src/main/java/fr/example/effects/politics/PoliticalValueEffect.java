package fr.example.effects.politics;

import fr.example.effects.Effect;
import fr.example.effects.EffectContext;
import fr.example.game.politics.PoliticalStats;

/**
 * Effet générique de modification des valeurs politiques.
 * Utilisé par décisions ET events.
 */
public final class PoliticalValueEffect implements Effect {

    private final PoliticalValueType type;
    private final PoliticalOperation operation;
    private final float value;

    public PoliticalValueEffect(
            PoliticalValueType type,
            PoliticalOperation operation,
            float value
    ) {
        this.type = type;
        this.operation = operation;
        this.value = value;
    }

    @Override
    public void apply(EffectContext ctx) {

        if (ctx == null || ctx.getWorld() == null) {
            System.err.println(
                    "[EFFECT][POLITICAL] Invalid EffectContext"
            );
            return;
        }

        PoliticalStats stats = ctx.getWorld().getPoliticalStats();

        if (stats == null) {
            System.err.println(
                    "[EFFECT][POLITICAL] PoliticalStats is null"
            );
            return;
        }

        switch (type) {

            case STABILITY -> {
                if (operation == PoliticalOperation.SET) {
                    stats.setStability(value);
                } else {
                    stats.addStability(value);
                }
            }

            case WAR_SUPPORT -> {
                if (operation == PoliticalOperation.SET) {
                    stats.setWarSupport(value);
                } else {
                    stats.addWarSupport(value);
                }
            }

            case LEGITIMACY -> {
                if (operation == PoliticalOperation.SET) {
                    stats.setLegitimacy(value);
                } else {
                    stats.addLegitimacy(value);
                }
            }

            case INFLUENCE -> {
                if (operation == PoliticalOperation.SET) {
                    stats.setInfluence(value);
                } else {
                    stats.addInfluence(value);
                }
            }

            case ADMIN_POINTS -> {
                if (operation == PoliticalOperation.SET) {
                    stats.setAdminPoints(value);
                } else {
                    stats.addAdminPoints(value);
                }
            }
        }

        System.out.println(
                "[EFFECT][POLITICAL] "
                        + operation + " "
                        + type + " "
                        + value
        );
    }
}
