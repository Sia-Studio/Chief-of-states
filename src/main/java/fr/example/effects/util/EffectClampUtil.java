package fr.example.effects.util;

public final class EffectClampUtil {

    private EffectClampUtil() {}

    public static float clampPercent(float v) {
        return Math.max(0f, Math.min(100f, v));
    }

    public static float clampPositive(float v) {
        return Math.max(0f, v);
    }
}
