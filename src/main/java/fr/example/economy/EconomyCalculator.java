package fr.example.economy;

import fr.example.economy.modifier.ModifierContainer;
import fr.example.modifier.ModifierInstance;

public class EconomyCalculator {

    private EconomyCalculator() {}

    public static double applyModifiers(
            double base,
            String key,
            ModifierContainer mods
    ) {
        if (mods == null || key == null) {
            return base;
        }

        double value = base;

        for (ModifierInstance m : mods.getAll()) {
            if (key.equals(m.getKey())) {
                value *= (1.0 + m.getValue());
            }
        }

        return value;
    }
}
