package fr.example.effects.cost;

import fr.example.game.country.CountryRuntime;

public interface Cost {

    boolean canPay(CountryRuntime country);

    void apply(CountryRuntime country);
}
