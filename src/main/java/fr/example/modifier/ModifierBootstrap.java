// file: src/main/java/fr/example/modifier/ModifierBootstrap.java
package fr.example.modifier;

import fr.example.economy.modifier.ModifierKeys;

public final class ModifierBootstrap {

    private ModifierBootstrap() {}

    public static void init() {

        // =========================
        // ECONOMY
        // =========================
        ModifierKeyRegistry.register(ModifierKeys.MONEY_INCOME, ModifierKeyMode.ADD);

        // ratios (+10% => 0.10)
        ModifierKeyRegistry.register(ModifierKeys.INDUSTRY_OUTPUT, ModifierKeyMode.MUL);
        ModifierKeyRegistry.register(ModifierKeys.MANPOWER_GAIN, ModifierKeyMode.MUL);

        // =========================
        // TAXATION (bounds) => ADD (points de %)
        // =========================
        ModifierKeyRegistry.register(ModifierKeys.MIN_LOWER_CLASS_TAXES,  ModifierKeyMode.ADD);
        ModifierKeyRegistry.register(ModifierKeys.MAX_LOWER_CLASS_TAXES,  ModifierKeyMode.ADD);

        ModifierKeyRegistry.register(ModifierKeys.MIN_MIDDLE_CLASS_TAXES, ModifierKeyMode.ADD);
        ModifierKeyRegistry.register(ModifierKeys.MAX_MIDDLE_CLASS_TAXES, ModifierKeyMode.ADD);

        ModifierKeyRegistry.register(ModifierKeys.MIN_UPPER_CLASS_TAXES,  ModifierKeyMode.ADD);
        ModifierKeyRegistry.register(ModifierKeys.MAX_UPPER_CLASS_TAXES,  ModifierKeyMode.ADD);

        // =========================
        // TRADE EXPORT BOUNDS (ratio ou %)
        // =========================
        ModifierKeyRegistry.register(ModifierKeys.MIN_EXPORT, ModifierKeyMode.ADD);
        ModifierKeyRegistry.register(ModifierKeys.MAX_EXPORT, ModifierKeyMode.ADD);

        // =========================
        // ✅ CUSTOM DUTIES BOUNDS (ratio ou %)
        // =========================
        ModifierKeyRegistry.register(ModifierKeys.MIN_CUSTOM_DUTY, ModifierKeyMode.ADD);
        ModifierKeyRegistry.register(ModifierKeys.MAX_CUSTOM_DUTY, ModifierKeyMode.ADD);

        // =========================
        // POLITICS (optionnel)
        // =========================
        ModifierKeyRegistry.register("stability", ModifierKeyMode.ADD);
        ModifierKeyRegistry.register("war_support", ModifierKeyMode.ADD);
        ModifierKeyRegistry.register("legitimacy", ModifierKeyMode.ADD);
        ModifierKeyRegistry.register("influence", ModifierKeyMode.ADD);
        ModifierKeyRegistry.register("admin_points", ModifierKeyMode.ADD);
    }
}