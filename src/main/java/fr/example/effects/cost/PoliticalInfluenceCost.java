package fr.example.effects.cost;

import fr.example.economy.ResourceType;
import fr.example.game.country.CountryRuntime;

public final class PoliticalInfluenceCost implements Cost {

    private final long amount;

    public PoliticalInfluenceCost(long amount) {
        this.amount = amount;
    }

    @Override
    public boolean canPay(CountryRuntime country) {
        return country.getEconomy()
                .get(ResourceType.POLITICAL_INFLUENCE) >= amount;
    }

    @Override
    public void apply(CountryRuntime country) {
        country.getEconomy()
                .add(ResourceType.POLITICAL_INFLUENCE, -amount);
    }


    public long getAmount() {
        return amount;
    }


}
