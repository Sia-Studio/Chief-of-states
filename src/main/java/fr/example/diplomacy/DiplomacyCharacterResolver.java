// file: src/main/java/fr/example/diplomacy/DiplomacyCharacterResolver.java
package fr.example.diplomacy;

import fr.example.characters.CharacterData;
import fr.example.characters.CharacterService;
import fr.example.characters.GenericCharacterFactory;
import fr.example.culture.CultureService;
import fr.example.map.country.CountryData;

import java.util.List;

public final class DiplomacyCharacterResolver {

    private DiplomacyCharacterResolver() {}

    public static CharacterData findFirstByRole(CountryData country, String role) {
        if (country == null || role == null || role.isBlank()) return null;

        List<String> ids = country.getCharacterIds();
        if (ids == null || ids.isEmpty()) return null;

        for (String id : ids) {
            if (id == null || id.isBlank()) continue;

            CharacterData c = CharacterService.getById(id);
            if (c == null) continue;

            List<String> roles = c.getRoles();
            if (roles != null && roles.contains(role)) {
                return c;
            }
        }

        return null;
    }

    public static CharacterData findFirstByAnyRole(CountryData country, String... rolesToMatch) {
        if (country == null || rolesToMatch == null || rolesToMatch.length == 0) return null;

        List<String> ids = country.getCharacterIds();
        if (ids == null || ids.isEmpty()) return null;

        for (String id : ids) {
            if (id == null || id.isBlank()) continue;

            CharacterData c = CharacterService.getById(id);
            if (c == null) continue;

            List<String> roles = c.getRoles();
            if (roles == null || roles.isEmpty()) continue;

            for (String role : rolesToMatch) {
                if (role != null && !role.isBlank() && roles.contains(role)) {
                    return c;
                }
            }
        }

        return null;
    }

    public static CharacterData generatePreviewGeneric(CountryData country, String role) {
        if (country == null || role == null || role.isBlank()) return null;

        String cultureId = null;
        try {
            cultureId = CultureService.resolveForCountry(country);
        } catch (Throwable ignored) {}

        if (cultureId == null || cultureId.isBlank()) {
            cultureId = country.getCulture();
        }

        if (cultureId == null || cultureId.isBlank()) {
            return null;
        }

        try {
            return GenericCharacterFactory.generate(
                    country.getId(),
                    cultureId,
                    "MALE",
                    45,
                    List.of(role)
            );
        } catch (Throwable t) {
            System.err.println("[DIPLO][GENERIC] Failed for country="
                    + country.getId() + " role=" + role + " : " + t);
            return null;
        }
    }
}