package fr.example.characters;

import fr.example.GameContext;
import fr.example.culture.CultureService;
import fr.example.game.country.CountryRuntime;
import fr.example.map.country.CountryData;
import fr.example.parties.Party;
import fr.example.parties.PartyLeaderService;
import fr.example.parties.PartyRegistry;

import java.util.List;

public final class CharacterAssignmentService {

    private CharacterAssignmentService() {}

    /**
     * Version compatible diplomatie / pays sans runtime.
     * Initialise au minimum :
     * - personnages JSON
     * - leaders de partis
     *
     * Si un runtime existe :
     * - rôles institutionnels
     * - advisors
     */
    public static void initForCountry(CountryData country) {
        if (country == null) return;

        String countryId = country.getId();
        if (countryId == null || countryId.isBlank()) return;

        CountryRuntime runtime = findRuntime(countryId);

        CharacterRegistry.clearCountry(countryId);

        // =================================================
        // LOAD CHARACTERS (JSON) -> recrute/active ceux listés
        // =================================================
        if (country.getCharacterIds() != null) {
            for (String charId : country.getCharacterIds()) {
                if (charId == null || charId.isBlank()) continue;

                CharacterData c = CharacterService.getById(charId);
                if (c != null) {
                    CharacterRegistry.register(countryId, c);
                }
            }
        }

        // =================================================
        // PARTY LEADERS
        // =================================================
        String cultureId = CultureService.resolveForCountry(country);
        for (Party p : PartyRegistry.getAll()) {
            if (p == null || p.getId() == null || p.getId().isBlank()) continue;
            PartyLeaderService.getOrCreateLeader(countryId, p.getId(), cultureId);
        }

        // =================================================
        // Si pas de runtime -> on s'arrête ici
        // (mais leaders de partis déjà présents)
        // =================================================
        if (runtime == null) {
            return;
        }

        // =================================================
        // UNIQUE INSTITUTION ROLES
        // =================================================
        resolveUniqueRole(runtime, CharacterRoleKeys.MONARCH);
        resolveUniqueRole(runtime, CharacterRoleKeys.HEIR);
        resolveUniqueRole(runtime, CharacterRoleKeys.PRESIDENT);
        resolveUniqueRole(runtime, CharacterRoleKeys.REPRESENTANT);
        resolveUniqueRole(runtime, CharacterRoleKeys.GENERAL_SECRETARY);
        resolveUniqueRole(runtime, CharacterRoleKeys.DICTATOR);
        resolveUniqueRole(runtime, CharacterRoleKeys.CARDINAL);
        resolveUniqueRole(runtime, CharacterRoleKeys.PM);

        // =================================================
        // MULTI ROLES
        // =================================================
        resolveMultiRole(runtime, CharacterRoleKeys.ADVISOR);
    }

    public static void initForCountry(CountryRuntime country) {
        if (country == null) return;

        String countryId = country.getId();
        if (countryId == null || countryId.isBlank()) return;

        CountryData data = country.getData();
        if (data == null) return;

        CharacterRegistry.clearCountry(countryId);

        // =================================================
        // LOAD CHARACTERS (JSON) -> recrute/active ceux listés
        // =================================================
        if (data.getCharacterIds() != null) {
            for (String charId : data.getCharacterIds()) {
                if (charId == null || charId.isBlank()) continue;

                CharacterData c = CharacterService.getById(charId);
                if (c != null) {
                    CharacterRegistry.register(countryId, c);
                }
            }
        }

        // =================================================
        // PARTY LEADERS
        // =================================================
        String cultureId = CultureService.resolveForCountry(data);
        for (Party p : PartyRegistry.getAll()) {
            if (p == null || p.getId() == null || p.getId().isBlank()) continue;
            PartyLeaderService.getOrCreateLeader(countryId, p.getId(), cultureId);
        }

        // =================================================
        // UNIQUE INSTITUTION ROLES
        // =================================================
        resolveUniqueRole(country, CharacterRoleKeys.MONARCH);
        resolveUniqueRole(country, CharacterRoleKeys.HEIR);
        resolveUniqueRole(country, CharacterRoleKeys.PRESIDENT);
        resolveUniqueRole(country, CharacterRoleKeys.REPRESENTANT);
        resolveUniqueRole(country, CharacterRoleKeys.GENERAL_SECRETARY);
        resolveUniqueRole(country, CharacterRoleKeys.DICTATOR);
        resolveUniqueRole(country, CharacterRoleKeys.CARDINAL);
        resolveUniqueRole(country, CharacterRoleKeys.PM);

        // =================================================
        // MULTI ROLES
        // =================================================
        resolveMultiRole(country, CharacterRoleKeys.ADVISOR);
    }

    private static void resolveUniqueRole(CountryRuntime country, String role) {
        if (country == null || role == null || role.isBlank()) return;
        if (!country.hasInstitutionRole(role)) return;

        String countryId = country.getId();

        if (!CharacterRegistry.getForRole(countryId, role).isEmpty()) {
            bindLegacyHolderIfNeeded(country, role);
            return;
        }

        CharacterData generated = generateGeneric(country, role);
        if (generated != null) {
            bindLegacyHolderIfNeeded(country, role);
        }
    }

    private static void resolveMultiRole(CountryRuntime country, String role) {
        if (country == null || role == null || role.isBlank()) return;
        if (!country.hasInstitutionRole(role)) return;

        String countryId = country.getId();

        int min = CharacterRoleKeys.ADVISOR.equals(role) ? 6 : 1;

        int current = CharacterRegistry.getForRole(countryId, role).size();
        if (current >= min) return;

        String culture = CultureService.resolveForCountry(country.getData());

        for (int i = current; i < min; i++) {
            CharacterData generic =
                    GenericCharacterFactory.generate(
                            countryId,
                            culture,
                            "MALE",
                            45,
                            List.of(role)
                    );

            CharacterRegistry.register(countryId, generic);
        }
    }

    private static CharacterData generateGeneric(CountryRuntime country, String role) {
        String culture = CultureService.resolveForCountry(country.getData());

        CharacterData generic =
                GenericCharacterFactory.generate(
                        country.getId(),
                        culture,
                        "MALE",
                        45,
                        List.of(role)
                );

        CharacterRegistry.register(country.getId(), generic);
        return generic;
    }

    private static void bindLegacyHolderIfNeeded(CountryRuntime country, String role) {
        if (country == null || role == null) return;

        CharacterData holder = CharacterRegistry.getSingleForRole(country.getId(), role);
        if (holder == null) return;

        if (CharacterRoleKeys.PRESIDENT.equals(role)) {
            country.setPresident(holder);
        } else if (CharacterRoleKeys.PM.equals(role)) {
            country.setPrimeMinister(holder);
        }
    }

    private static CountryRuntime findRuntime(String countryId) {
        try {
            if (countryId == null || countryId.isBlank()) return null;
            if (GameContext.getWorldOrNull() == null) return null;
            return GameContext.getWorldOrNull().getCountry(countryId);
        } catch (Throwable t) {
            return null;
        }
    }
}