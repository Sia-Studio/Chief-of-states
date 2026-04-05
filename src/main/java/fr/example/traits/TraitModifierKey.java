package fr.example.traits;

import fr.example.modifier.ModifierKeyMode;

public final class TraitModifierKey {

    private final String baseKey;         // ex: "stability", "money_income"
    private final ModifierKeyMode mode;   // ADD / MUL

    public TraitModifierKey(String baseKey, ModifierKeyMode mode) {
        this.baseKey = baseKey;
        this.mode = mode;
    }

    public String getBaseKey() {
        return baseKey;
    }

    public ModifierKeyMode getMode() {
        return mode;
    }

    @Override
    public String toString() {
        return mode + "_" + baseKey;
    }
}
