package fr.example.effects.cost;

import fr.example.game.country.CountryRuntime;

/**
 * TEMPORAIRE : en attente d'une ressource politique réelle
 */
public final class PoliticalPowerCost implements Cost {

    private final int amount;

    public PoliticalPowerCost(int amount) {
        this.amount = amount;
    }

    @Override
    public boolean canPay(CountryRuntime country) {
        return true; // TODO brancher sur CountryEconomy
    }

    @Override
    public void apply(CountryRuntime country) {
        // TODO implémenter quand la ressource existe
    }

    public int getAmount() {
        return amount;
    }
}
