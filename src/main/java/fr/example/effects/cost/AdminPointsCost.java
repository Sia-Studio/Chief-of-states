// file: src/main/java/fr/example/effects/cost/AdminPointsCost.java
package fr.example.effects.cost;

import fr.example.economy.ResourceType;
import fr.example.game.country.CountryRuntime;

public final class AdminPointsCost implements Cost {

    private final long amount;

    public AdminPointsCost(long amount) {
        this.amount = Math.max(0L, amount);
    }

    @Override
    public boolean canPay(CountryRuntime country) {
        if (country == null || country.getEconomy() == null) return false;
        return country.getEconomy().get(ResourceType.ADMIN_POINTS) >= amount;
    }

    @Override
    public void apply(CountryRuntime country) {
        if (country == null || country.getEconomy() == null) return;
        country.getEconomy().add(ResourceType.ADMIN_POINTS, -amount);
    }

    public long getAmount() {
        return amount;
    }
}