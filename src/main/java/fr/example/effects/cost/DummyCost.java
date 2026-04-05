package fr.example.effects.cost;

import fr.example.game.country.CountryRuntime;

public final class DummyCost implements Cost {

    @Override
    public boolean canPay(CountryRuntime country) {
        return true;
    }

    @Override
    public void apply(CountryRuntime country) {
        // TODO implémenter la ressource plus tard
    }
}
