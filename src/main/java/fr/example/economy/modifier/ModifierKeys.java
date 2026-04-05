// file: src/main/java/fr/example/economy/modifier/ModifierKeys.java
package fr.example.economy.modifier;

public final class ModifierKeys {

    public static final String MONEY_INCOME    = "money_income";
    public static final String INDUSTRY_OUTPUT = "industry_output";
    public static final String MANPOWER_GAIN   = "manpower_gain";

    public static final String MIN_LOWER_CLASS_TAXES  = "min_lower_class_taxes";
    public static final String MAX_LOWER_CLASS_TAXES  = "max_lower_class_taxes";

    public static final String MIN_MIDDLE_CLASS_TAXES = "min_middle_class_taxes";
    public static final String MAX_MIDDLE_CLASS_TAXES = "max_middle_class_taxes";

    public static final String MIN_UPPER_CLASS_TAXES  = "min_upper_class_taxes";
    public static final String MAX_UPPER_CLASS_TAXES  = "max_upper_class_taxes";

    // ✅ TRADE EXPORT BOUNDS (laws) — % (0..100 ou ratio 0..1 converti)
    public static final String MIN_EXPORT = "min_export";
    public static final String MAX_EXPORT = "max_export";

    // ✅ NEW: CUSTOM DUTIES BOUNDS — % (0..100 ou ratio 0..1 converti)
    public static final String MIN_CUSTOM_DUTY = "min_custom_duty";
    public static final String MAX_CUSTOM_DUTY = "max_custom_duty";

    private ModifierKeys() {}
}