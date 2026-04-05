package fr.example.map.country;

import fr.example.culture.CultureData;
import fr.example.culture.CultureService;

/**
 * Résolution propre de la culture d’un pays.
 *
 * - Aucune réflexion
 * - Fallback garanti
 */
public final class CountryCultureResolver {

    private CountryCultureResolver() {}

    public static CultureData resolve(CountryData country) {

        if (country == null) {
            return CultureService.get(
                    CultureService.GENERIC_CULTURE_ID
            );
        }

        String cultureId = country.getCulture();

        if (cultureId == null || cultureId.isBlank()) {
            return CultureService.get(
                    CultureService.GENERIC_CULTURE_ID
            );
        }

        return CultureService.get(cultureId);
    }
}
