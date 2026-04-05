package fr.example.modifier;

public class ModifierInstance {

    private final String id;
    private final String key;
    private final double value;

    private final ModifierDurationUnit unit;
    private int remaining; // nombre d'unités restantes (0 = expiré). Ignoré si PERMANENT.

    private ModifierInstance(String id, String key, double value, ModifierDurationUnit unit, int remaining) {
        this.id = id;
        this.key = key;
        this.value = value;
        this.unit = unit == null ? ModifierDurationUnit.PERMANENT : unit;

        if (this.unit == ModifierDurationUnit.PERMANENT) {
            this.remaining = -1;
        } else {
            this.remaining = Math.max(0, remaining);
        }
    }

    // =================================================
    // FACTORIES
    // =================================================

    public static ModifierInstance permanent(String id, String key, double value) {
        return new ModifierInstance(id, key, value, ModifierDurationUnit.PERMANENT, -1);
    }

    /** Version générique : timed avec unité + amount */
    public static ModifierInstance timed(String id, String key, double value, ModifierDurationUnit unit, int amount) {
        return new ModifierInstance(id, key, value, unit, amount);
    }

    // ---- helpers demandés ----

    public static ModifierInstance minuted(String id, String key, double value, int minutes) {
        return timed(id, key, value, ModifierDurationUnit.MINUTED, minutes);
    }

    public static ModifierInstance hourly(String id, String key, double value, int hours) {
        return timed(id, key, value, ModifierDurationUnit.HOURLY, hours);
    }

    public static ModifierInstance daily(String id, String key, double value, int days) {
        return timed(id, key, value, ModifierDurationUnit.DAILY, days);
    }

    public static ModifierInstance weekly(String id, String key, double value, int weeks) {
        return timed(id, key, value, ModifierDurationUnit.WEEKLY, weeks);
    }

    public static ModifierInstance monthly(String id, String key, double value, int months) {
        return timed(id, key, value, ModifierDurationUnit.MONTHLY, months);
    }

    public static ModifierInstance yearly(String id, String key, double value, int years) {
        return timed(id, key, value, ModifierDurationUnit.YEARLY, years);
    }

    // =================================================
    // TICK
    // =================================================

    /**
     * Décrémente d'UNE unité (celle du modifier).
     * -> Doit être appelé UNIQUEMENT quand l'unité s'écoule (minute/hour/day/etc).
     */
    public void tickOneUnit() {
        if (unit == ModifierDurationUnit.PERMANENT) return;
        if (remaining > 0) remaining--;
    }

    public boolean expired() {
        if (unit == ModifierDurationUnit.PERMANENT) return false;
        return remaining == 0;
    }

    // =================================================
    // GETTERS
    // =================================================

    public String getId() { return id; }
    public String getKey() { return key; }
    public double getValue() { return value; }

    public ModifierDurationUnit getUnit() { return unit; }

    /**
     * -1 si permanent
     */
    public int getRemaining() { return remaining; }

    /**
     * Compat ancienne API :
     * - permanent => -1
     * - daily => remaining
     * - autres unités => 0 (car ce n'est plus des "days")
     */
    public int getDays() {
        if (unit == ModifierDurationUnit.PERMANENT) return -1;
        if (unit == ModifierDurationUnit.DAILY) return remaining;
        return 0;
    }
}
