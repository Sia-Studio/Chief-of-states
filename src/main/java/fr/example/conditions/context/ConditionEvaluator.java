// file: src/main/java/fr/example/conditions/context/ConditionEvaluator.java
package fr.example.conditions.context;

import fr.example.GameContext;
import fr.example.conditions.ConditionContext;
import fr.example.effects.laws.UnlockLawEffect;

import java.util.List;
import java.util.Map;

public class ConditionEvaluator {

    public boolean matches(
            Map<String, Object> conditions,
            ConditionContext ctx,
            PartyContext parties
    ) {

        if (conditions == null || conditions.isEmpty()) {
            return true;
        }

        for (Map.Entry<String, Object> entry : conditions.entrySet()) {

            String key = entry.getKey();
            Object value = entry.getValue();

            // =========================
            // LOGICAL BLOCKS
            // =========================

            if ("AND".equals(key)) {
                return evalAND(value, ctx, parties);
            }

            if ("OR".equals(key)) {
                return evalOR(value, ctx, parties);
            }

            if ("NOR".equals(key)) {
                return !evalOR(value, ctx, parties);
            }

            if ("NOT".equals(key)) {
                if (value instanceof Map<?, ?> map) {
                    return !matches((Map<String, Object>) map, ctx, parties);
                }
                return true;
            }

            if ("OR_TWO".equals(key)) {
                return evalORTWO(value, ctx, parties);
            }

            // =========================
            // ATOMIC CONDITIONS
            // =========================

            if (!evaluateAtomic(key, value, ctx, parties)) {
                return false;
            }
        }

        return true;
    }

    // =================================================
    // LOGICAL EVALUATION
    // =================================================

    private boolean evalAND(Object value, ConditionContext ctx, PartyContext parties) {

        if (value instanceof Map<?, ?> map) {
            return matches((Map<String, Object>) map, ctx, parties);
        }

        if (value instanceof List<?> list) {

            for (Object obj : list) {

                if (obj instanceof Map<?, ?> m) {

                    if (!matches((Map<String, Object>) m, ctx, parties)) {
                        return false;
                    }
                }
            }

            return true;
        }

        return true;
    }

    private boolean evalOR(Object value, ConditionContext ctx, PartyContext parties) {

        if (value instanceof Map<?, ?> map) {

            for (Object v : map.values()) {

                if (v instanceof Map<?, ?> m) {

                    if (matches((Map<String, Object>) m, ctx, parties)) {
                        return true;
                    }
                }
            }

            return false;
        }

        if (value instanceof List<?> list) {

            for (Object obj : list) {

                if (obj instanceof Map<?, ?> m) {

                    if (matches((Map<String, Object>) m, ctx, parties)) {
                        return true;
                    }
                }
            }

            return false;
        }

        return false;
    }

    private boolean evalORTWO(Object value, ConditionContext ctx, PartyContext parties) {

        int ok = 0;

        if (value instanceof Map<?, ?> map) {

            for (Object v : map.values()) {

                if (v instanceof Map<?, ?> m) {

                    if (matches((Map<String, Object>) m, ctx, parties)) {
                        ok++;
                    }
                }
            }
        }

        return ok >= 2;
    }

    // =================================================
    // ATOMIC CONDITIONS
    // =================================================

    private boolean evaluateAtomic(
            String key,
            Object value,
            ConditionContext ctx,
            PartyContext parties
    ) {

        PoliticalContext political = ctx.political();
        InputContext input = ctx.input();
        CharacterContext characters = ctx.characters();

        switch (key) {

            case "ideology":
                return value.equals(political.getIdeology());

            case "ruling_party":
                return value.equals(political.getRulingParty());

            case "has_flag":
                return GameContext.getFlag(String.valueOf(value));

            case "law_unlocked": {

                String raw = String.valueOf(value);

                String[] p = raw.split(":");

                if (p.length < 2) return false;

                String flag = UnlockLawEffect.buildFlag(p[0], p[1]);

                return GameContext.getFlag(flag);
            }

            case "has_character":
                return characters.hasCharacter(String.valueOf(value));

            case "button_clicked":
                return input.wasButtonClicked(String.valueOf(value));

            case "flag_clicked":
                return input.wasFlagClicked();

            case "state_clicked":
                return input.wasStateClicked();
        }

        return false;
    }
}