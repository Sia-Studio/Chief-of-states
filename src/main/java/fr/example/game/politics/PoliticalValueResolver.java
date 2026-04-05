package fr.example.game.politics;

import fr.example.game.country.CountryRuntime;
import fr.example.modifier.ModifierService;

public final class PoliticalValueResolver {

    private PoliticalValueResolver() {}

    // -------------------------
    // Percent values (0..100)
    // -------------------------
    public static double stability(CountryRuntime c, double base) {
        return clampPercent(apply(c, "stability", base));
    }

    public static double warSupport(CountryRuntime c, double base) {
        return clampPercent(apply(c, "war_support", base));
    }

    public static double legitimacy(CountryRuntime c, double base) {
        return clampPercent(apply(c, "legitimacy", base));
    }

    // -------------------------
    // Point values (>= 0)
    // -------------------------
    public static double influence(CountryRuntime c, double base) {
        return clampNonNeg(apply(c, "influence", base));
    }

    public static double adminPoints(CountryRuntime c, double base) {
        return clampNonNeg(apply(c, "admin_points", base));
    }

    // =================================================
    // Internals
    // =================================================
    private static double apply(CountryRuntime c, String key, double base) {
        if (c == null || c.getModifiers() == null) return base;
        ModifierService ms = new ModifierService(c.getModifiers());
        return ms.apply(key, base);
    }

    private static double clampPercent(double v) {
        if (v < 0) return 0;
        if (v > 100) return 100;
        return v;
    }

    private static double clampNonNeg(double v) {
        return Math.max(0, v);
    }
}
