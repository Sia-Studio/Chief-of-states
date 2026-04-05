package fr.example.laws.national;

import fr.example.game.country.CountryRuntime;

/**
 * API simple : add/remove via ID.
 * Le runtime réel (modifiers) est fait via le container.
 */
public final class NationalLawService {

    private NationalLawService() {}

    public static void add(CountryRuntime country, String lawId) {
        if (country == null || lawId == null || lawId.isBlank()) return;

        NationalLawData data = NationalLawRegistry.get(lawId);
        if (data == null) {
            System.err.println("[NATIONAL_LAWS] Unknown id: " + lawId);
            return;
        }

        // ✅ nécessite country.getNationalLaws()
        country.getNationalLaws().add(data, country.getModifiers());
    }

    public static void remove(CountryRuntime country, String lawId) {
        if (country == null || lawId == null || lawId.isBlank()) return;

        country.getNationalLaws().remove(lawId, country.getModifiers());
    }
}