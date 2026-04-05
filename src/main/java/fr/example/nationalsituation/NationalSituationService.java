package fr.example.nationalsituation;

import fr.example.game.country.CountryRuntime;

/**
 * API simple : add/remove via ID.
 * Le runtime réel (modifiers) est fait via le container.
 */
public final class NationalSituationService {

    private NationalSituationService() {}

    public static void add(CountryRuntime country, String situationId) {
        if (country == null || situationId == null || situationId.isBlank()) return;

        NationalSituationData data = NationalSituationRegistry.get(situationId);
        if (data == null) {
            System.err.println("[NATIONAL_SITUATION] Unknown id: " + situationId);
            return;
        }

        country.getNationalSituations()
                .add(data, country.getModifiers());
    }

    public static void remove(CountryRuntime country, String situationId) {
        if (country == null || situationId == null || situationId.isBlank()) return;

        country.getNationalSituations()
                .remove(situationId, country.getModifiers());
    }
}
