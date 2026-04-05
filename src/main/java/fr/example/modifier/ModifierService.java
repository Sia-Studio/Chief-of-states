package fr.example.modifier;

import fr.example.economy.modifier.ModifierContainer;

import java.util.List;

public final class ModifierService {

    private final ModifierContainer container;

    public ModifierService(ModifierContainer container) {
        this.container = container;
    }

    public double getAdd(String key) {
        return accumulate(key, ModifierKeyMode.ADD);
    }

    public double getMul(String key) {
        return accumulate(key, ModifierKeyMode.MUL);
    }

    public double apply(String key, double base) {
        double add = getAdd(key);
        double mul = getMul(key);
        return (base + add) * (1.0 + mul);
    }

    private double accumulate(String key, ModifierKeyMode expectedMode) {
        if (container == null) return 0.0;
        if (key == null || key.isBlank()) return 0.0;

        ModifierKeyMode mode = ModifierKeyRegistry.getMode(key);
        if (mode != expectedMode) return 0.0;

        List<ModifierInstance> all = container.getAll();

        double sum = 0.0;
        for (ModifierInstance m : all) {
            if (key.equals(m.getKey())) {
                sum += m.getValue();
            }
        }
        return sum;
    }
}
