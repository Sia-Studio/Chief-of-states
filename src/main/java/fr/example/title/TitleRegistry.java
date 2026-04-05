// file: src/main/java/fr/example/title/TitleRegistry.java
package fr.example.title;

import fr.example.conditions.ConditionContext;
import fr.example.game.country.CountryRuntime;
import fr.example.government.GovernmentModel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class TitleRegistry {

    private static final List<TitleDef> ALL = new ArrayList<>();

    private TitleRegistry() {}

    public static void setAll(List<TitleDef> defs) {
        ALL.clear();
        if (defs != null) {
            ALL.addAll(defs);
        }
    }

    public static List<TitleDef> getAll() {
        return Collections.unmodifiableList(ALL);
    }

    public static TitleDef getById(String id) {
        if (id == null || id.isBlank()) return null;

        for (TitleDef def : ALL) {
            if (def == null) continue;
            if (id.equalsIgnoreCase(def.getId())) {
                return def;
            }
        }
        return null;
    }

    public static List<TitleDef> findAutoApplyMatches(
            CountryRuntime country,
            GovernmentModel gov,
            ConditionContext ctx
    ) {
        List<TitleDef> out = new ArrayList<>();

        for (TitleDef def : ALL) {
            if (def == null) continue;
            if (!def.isAutoApply()) continue;
            if (!def.matches(country, gov, ctx)) continue;
            out.add(def);
        }

        return out;
    }

    public static TitleDef findBestMatch(
            CountryRuntime country,
            GovernmentModel gov,
            ConditionContext ctx
    ) {
        TitleDef best = null;
        int bestScore = Integer.MIN_VALUE;

        for (TitleDef def : ALL) {
            if (def == null) continue;
            if (!def.isAutoApply()) continue;
            if (!def.matches(country, gov, ctx)) continue;

            int score = def.computeScore(country, gov);
            if (best == null || score > bestScore) {
                best = def;
                bestScore = score;
            }
        }

        return best;
    }
}