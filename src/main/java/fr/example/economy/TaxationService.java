// file: src/main/java/fr/example/economy/TaxationService.java
package fr.example.economy;

import fr.example.economy.modifier.ModifierKeys;
import fr.example.economy.modifier.ModifierContainer;
import fr.example.modifier.ModifierInstance;

public final class TaxationService {

    private TaxationService() {}

    /** Clamp 0..100 + bornes (min/max) venant des modifiers */
    public static int clampRate(TaxClass cls, int wanted, ModifierContainer countryMods) {

        int min = getMin(cls, countryMods);
        int max = getMax(cls, countryMods);

        // sécurité
        if (min < 0) min = 0;
        if (max > 100) max = 100;
        if (max < min) {
            // cas loi mal configurée : on force cohérence
            int t = max;
            max = min;
            min = t;
        }

        int v = wanted;
        if (v < 0) v = 0;
        if (v > 100) v = 100;

        if (v < min) v = min;
        if (v > max) v = max;

        return v;
    }

    public static int getMin(TaxClass cls, ModifierContainer countryMods) {
        return (int) Math.round(sumAdd(keyMin(cls), countryMods));
    }

    public static int getMax(TaxClass cls, ModifierContainer countryMods) {
        // défaut 100 si aucun max n’est défini
        double sum = sumAdd(keyMax(cls), countryMods);
        if (countryMods == null) return 100;

        boolean hasAny = hasKey(keyMax(cls), countryMods);
        if (!hasAny) return 100;

        return (int) Math.round(sum);
    }

    private static String keyMin(TaxClass cls) {
        return switch (cls) {
            case LOWER -> ModifierKeys.MIN_LOWER_CLASS_TAXES;
            case MIDDLE -> ModifierKeys.MIN_MIDDLE_CLASS_TAXES;
            case UPPER -> ModifierKeys.MIN_UPPER_CLASS_TAXES;
        };
    }

    private static String keyMax(TaxClass cls) {
        return switch (cls) {
            case LOWER -> ModifierKeys.MAX_LOWER_CLASS_TAXES;
            case MIDDLE -> ModifierKeys.MAX_MIDDLE_CLASS_TAXES;
            case UPPER -> ModifierKeys.MAX_UPPER_CLASS_TAXES;
        };
    }

    private static boolean hasKey(String key, ModifierContainer mods) {
        if (mods == null || key == null) return false;
        for (ModifierInstance m : mods.getAll()) {
            if (key.equals(m.getKey())) return true;
        }
        return false;
    }

    /**
     * Ici on somme en ADD "brut" (ex: +5 => 5%).
     * (On reste aligné avec ton EconomyCalculator qui lit ModifierInstance directement.)
     */
    private static double sumAdd(String key, ModifierContainer mods) {
        if (mods == null || key == null || key.isBlank()) return 0.0;

        double sum = 0.0;
        for (ModifierInstance m : mods.getAll()) {
            if (key.equals(m.getKey())) {
                sum += m.getValue();
            }
        }
        return sum;
    }
}
