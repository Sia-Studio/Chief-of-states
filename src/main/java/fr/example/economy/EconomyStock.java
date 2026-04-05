package fr.example.economy;

import java.util.EnumMap;

public class EconomyStock {

    private final EnumMap<ResourceType, Double> values =
            new EnumMap<>(ResourceType.class);

    public EconomyStock() {
        for (ResourceType r : ResourceType.values()) {
            values.put(r, 0.0);
        }
    }

    public double get(ResourceType r) {
        return values.get(r);
    }

    public void add(ResourceType r, double amount) {
        values.put(r, values.get(r) + amount);
    }

    public void multiply(ResourceType r, double factor) {
        values.put(r, values.get(r) * factor);
    }

    public EnumMap<ResourceType, Double> getAll() {
        return values;
    }
}

