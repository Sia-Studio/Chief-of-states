// file: src/main/java/fr/example/economy/modifier/ModifierContainer.java
package fr.example.economy.modifier;

import fr.example.modifier.ModifierDurationUnit;
import fr.example.modifier.ModifierInstance;

import java.util.ArrayList;
import java.util.List;

public class ModifierContainer {

    private final List<ModifierInstance> modifiers =
            new ArrayList<>();

    public void add(ModifierInstance modifier) {
        if (modifier != null) {
            modifiers.add(modifier);
        }
    }

    public void removeById(String id) {
        if (id == null || id.isBlank()) return;
        modifiers.removeIf(m -> id.equals(m.getId()));
    }

    public void removeByKey(String key) {
        if (key == null || key.isBlank()) return;
        modifiers.removeIf(m -> key.equals(m.getKey()));
    }

    /**
     * Compat : ancien tick journalier.
     * (appelle maintenant tick(DAILY))
     */
    public void tick() {
        tick(ModifierDurationUnit.DAILY);
    }

    /**
     * Tick d’une unité donnée.
     * À appeler quand l’unité s’écoule réellement :
     * - chaque minute -> tick(MINUTED)
     * - chaque heure  -> tick(HOURLY)
     * - chaque jour   -> tick(DAILY)
     * etc.
     */
    public void tick(ModifierDurationUnit unit) {
        if (unit == null) return;

        for (ModifierInstance m : modifiers) {
            if (m.getUnit() == unit) {
                m.tickOneUnit();
            }
        }
        modifiers.removeIf(ModifierInstance::expired);
    }

    public List<ModifierInstance> getAll() {
        return List.copyOf(modifiers);
    }

    // =================================================
    // ✅ AGGREGATION API (needed by MarketGuiController)
    // =================================================

    /** Somme des modifiers pour une key (double). */
    public double getDouble(String key, double def) {
        if (key == null || key.isBlank()) return def;

        double sum = 0.0;
        boolean found = false;

        for (ModifierInstance m : modifiers) {
            if (m == null) continue;
            if (!key.equals(m.getKey())) continue;

            found = true;

            Double v = readModifierNumericValue(m);
            if (v != null) sum += v;
        }

        return found ? sum : def;
    }

    /** Somme des modifiers pour une key (long). */
    public long getLong(String key, long def) {
        double d = getDouble(key, Double.NaN);
        if (Double.isNaN(d)) return def;
        return Math.round(d);
    }

    private static Double readModifierNumericValue(ModifierInstance m) {
        try {
            // getValue()
            try {
                var mm = m.getClass().getMethod("getValue");
                Object out = mm.invoke(m);
                if (out instanceof Number n) return n.doubleValue();
            } catch (NoSuchMethodException ignored) {}

            // getAmount()
            try {
                var mm = m.getClass().getMethod("getAmount");
                Object out = mm.invoke(m);
                if (out instanceof Number n) return n.doubleValue();
            } catch (NoSuchMethodException ignored) {}

            // getDelta()
            try {
                var mm = m.getClass().getMethod("getDelta");
                Object out = mm.invoke(m);
                if (out instanceof Number n) return n.doubleValue();
            } catch (NoSuchMethodException ignored) {}

        } catch (Throwable ignored) {}

        return null;
    }
}