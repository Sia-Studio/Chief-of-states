package fr.example.characters.culture;

import fr.example.culture.CultureData;
import fr.example.culture.CultureService;

import java.util.List;

/**
 * Fournit la chaîne culturelle complète à tester
 * (culture → heritage → proto → GENERIC).
 */
public final class CultureCascadeHelper {

    private CultureCascadeHelper() {}

    public static List<CultureData> resolve(String cultureId) {
        return CultureService.resolveCascade(cultureId);
    }
}
