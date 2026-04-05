package fr.example.decisions;

import fr.example.GameContext;
import fr.example.conditions.ConditionContext;
import fr.example.effects.EffectContext;
import fr.example.effects.EffectExecutor;
import fr.example.game.country.CountryRuntime;
import fr.example.map.State;

import java.util.*;

public final class DecisionService {

    private static final Map<String, DecisionCategoryDef> categories =
            new LinkedHashMap<>();

    private static final Map<String, DecisionDef> decisions =
            new LinkedHashMap<>();

    private static final Map<String, DecisionRuntime> runtime =
            new HashMap<>();

    private DecisionService() {}

    public static void registerCategory(DecisionCategoryDef def) {
        if (def == null || def.id == null || def.id.isBlank()) {
            throw new IllegalArgumentException("Invalid DecisionCategoryDef");
        }
        categories.put(norm(def.id), def);
    }

    public static void registerDecision(DecisionDef def) {
        if (def == null || def.id == null || def.id.isBlank()) {
            throw new IllegalArgumentException("Invalid DecisionDef");
        }
        decisions.put(norm(def.id), def);
    }

    public static DecisionDef getDecision(String id) {
        return decisions.get(norm(id));
    }

    public static ConditionContext buildConditionContext() {

        ConditionContext ctx = new ConditionContext();

        if (GameContext.hasPlayerCountry()) {
            CountryRuntime country = GameContext.getPlayerCountry();
            ctx.setCountryId(country.getId());
        }

        return ctx;
    }

    public static List<DecisionCategoryDef> getVisibleCategories() {

        ConditionContext ctx = buildConditionContext();

        return categories.values().stream()
                .filter(c -> c.visible == null || c.visible.evaluate(ctx))
                .filter(c -> c.allow == null || c.allow.evaluate(ctx))
                .toList();
    }

    public static List<DecisionDef> getDecisionsForCategory(String categoryId) {

        ConditionContext ctx = buildConditionContext();
        String wanted = norm(categoryId);

        return decisions.values().stream()
                .filter(d -> norm(d.category).equals(wanted))
                .filter(d -> d.visible == null || d.visible.evaluate(ctx))
                .toList();
    }

    public static boolean isAvailable(DecisionDef def) {

        if (def == null) return false;
        if (!GameContext.hasPlayerCountry()) return false;

        CountryRuntime country = GameContext.getPlayerCountry();
        ConditionContext ctx = buildConditionContext();

        if (def.allow != null && !def.allow.evaluate(ctx)) return false;
        if (def.cost != null && !def.cost.canPay(country)) return false;

        DecisionRuntime rt = runtime.get(norm(def.id));
        if (rt != null && !rt.isAvailable()) return false;

        return true;
    }

    public static void takeDecision(DecisionDef def) {

        if (def == null) return;
        if (!isAvailable(def)) return;

        CountryRuntime country = GameContext.getPlayerCountry();

        DecisionRuntime rt =
                runtime.computeIfAbsent(norm(def.id), k -> new DecisionRuntime());

        if (def.cost != null) def.cost.apply(country);

        EffectContext ctx =
                new EffectContext(GameContext.getWorld(), country, (State) null);

        EffectExecutor.execute(def.effects, ctx);

        rt.onTaken(def.cooldownDays);
    }

    public static void debugDump() {
        System.out.println("[DECISIONS] categories=" + categories.size());
        System.out.println("[DECISIONS] decisions=" + decisions.size());
    }

    private static String norm(String s) {
        if (s == null) return "";
        String v = s.trim();
        if (v.startsWith("\"") && v.endsWith("\"") && v.length() >= 2) {
            v = v.substring(1, v.length() - 1);
        }
        return v.trim();
    }
}
