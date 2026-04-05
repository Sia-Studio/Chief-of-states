package fr.example.modifier;

import fr.example.economy.modifier.ModifierContainer;

import java.util.Map;

public final class ModifierApplier {

    private ModifierApplier() {}

    public static void applyPermanent(ModifierContainer container, String modifierId) {
        applyTimed(container, modifierId, ModifierDurationUnit.PERMANENT, -1);
    }

    public static void applyTimed(
            ModifierContainer container,
            String modifierId,
            ModifierDurationUnit unit,
            int amount
    ) {
        if (container == null) return;
        if (modifierId == null || modifierId.isBlank()) return;

        ModifierDefinition def = ModifierDatabase.get(modifierId);
        if (def == null) {
            System.out.println("[MODIFIER][APPLY][SKIP] unknown def id=" + modifierId);
            return;
        }

        for (Map.Entry<String, Double> e : def.getEffects().entrySet()) {
            String key = e.getKey();
            double value = e.getValue();

            ModifierInstance inst =
                    (unit == ModifierDurationUnit.PERMANENT)
                            ? ModifierInstance.permanent(modifierId, key, value)
                            : ModifierInstance.timed(modifierId, key, value, unit, amount);

            container.add(inst);
        }

        System.out.println("[MODIFIER][APPLY] id=" + modifierId + " unit=" + unit + " amount=" + amount + " effects=" + def.getEffects().size());
    }

    // Helpers demandés
    public static void applyMinuted(ModifierContainer c, String id, int minutes) {
        applyTimed(c, id, ModifierDurationUnit.MINUTED, minutes);
    }

    public static void applyHourly(ModifierContainer c, String id, int hours) {
        applyTimed(c, id, ModifierDurationUnit.HOURLY, hours);
    }

    public static void applyDaily(ModifierContainer c, String id, int days) {
        applyTimed(c, id, ModifierDurationUnit.DAILY, days);
    }

    public static void applyWeekly(ModifierContainer c, String id, int weeks) {
        applyTimed(c, id, ModifierDurationUnit.WEEKLY, weeks);
    }

    public static void applyMonthly(ModifierContainer c, String id, int months) {
        applyTimed(c, id, ModifierDurationUnit.MONTHLY, months);
    }

    public static void applyYearly(ModifierContainer c, String id, int years) {
        applyTimed(c, id, ModifierDurationUnit.YEARLY, years);
    }
}
