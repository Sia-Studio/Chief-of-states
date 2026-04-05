package fr.example.diplomacy;

import fr.example.map.State;

/**
 * Résultat d’un clic sur la carte.
 * Transporteur de données, sans logique.
 */
public final class CountryClickResult {

    private final String countryId;
    private final State state;

    public CountryClickResult(
            String countryId,
            State state
    ) {
        this.countryId = countryId;
        this.state = state;
    }

    public String getCountryId() {
        return countryId;
    }

    public State getState() {
        return state;
    }
}
