// file: src/main/java/fr/example/translation/TranslationService.java
package fr.example.translations;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * TranslationService
 *
 * Supporte:
 * - &key => lookup dans translations
 * - Expansion récursive des &... présents DANS la valeur traduite
 *
 * Ne dépend pas du YAML parser (juste d'un Map).
 */
public final class TranslationService {

    private static final int MAX_DEPTH = 12;

    // Détecte &KeyName (on accepte lettres, chiffres, ., _, -)
    private static final Pattern AMP_KEY =
            Pattern.compile("&([A-Za-z0-9_.\\-]+)");

    private TranslationService() {}

    /**
     * Résout une chaine qui peut contenir des &keys.
     * Exemple: "Lulu &Lalala" => "Lulu Lopi"
     */
    public static String resolveText(String input, Map<String, String> translations) {
        if (input == null) return null;
        if (translations == null || translations.isEmpty()) return input;

        // Optimisation : si pas de &, renvoie direct
        if (input.indexOf('&') < 0) return input;

        return expandAmpKeys(input, translations, new HashSet<>(), 0);
    }

    /**
     * Traduit une key (avec ou sans & en entrée), et résout aussi les & internes.
     */
    public static String translateKey(String keyOrAmp, Map<String, String> translations) {
        if (keyOrAmp == null) return null;
        if (translations == null || translations.isEmpty()) return keyOrAmp;

        String raw = keyOrAmp.trim();
        if (raw.isEmpty()) return raw;

        String key = raw.startsWith("&") ? raw.substring(1) : raw;

        String base = translations.get(key);
        if (base == null) {
            // fallback : retourne la clé originale (ou "" si tu préfères)
            return raw;
        }

        // La valeur peut contenir des &... => expansion
        return expandAmpKeys(base, translations, new HashSet<>(List.of(key)), 0);
    }

    // =================================================
    // Internal: expansion récursive des &keys
    // =================================================
    private static String expandAmpKeys(
            String text,
            Map<String, String> translations,
            Set<String> visited,
            int depth
    ) {
        if (text == null) return null;
        if (depth > MAX_DEPTH) return text;
        if (text.indexOf('&') < 0) return text;

        Matcher m = AMP_KEY.matcher(text);
        StringBuffer out = new StringBuffer();

        boolean changed = false;

        while (m.find()) {
            String key = m.group(1);

            // boucle détectée => on remplace par la clé brute ou on laisse tel quel
            if (visited.contains(key)) {
                // choix: on laisse la clé visible pour debug
                m.appendReplacement(out, Matcher.quoteReplacement("&" + key));
                continue;
            }

            String rep = translations.get(key);
            if (rep == null) {
                // clé inconnue => on laisse tel quel
                m.appendReplacement(out, Matcher.quoteReplacement("&" + key));
                continue;
            }

            changed = true;

            visited.add(key);
            // On expand la valeur traduite elle-même (récursif)
            String expanded = expandAmpKeys(rep, translations, visited, depth + 1);
            visited.remove(key);

            m.appendReplacement(out, Matcher.quoteReplacement(expanded));
        }

        m.appendTail(out);

        // Si on a remplacé quelque chose, il peut rester des &... => on boucle une fois
        String result = out.toString();
        if (changed && result.indexOf('&') >= 0) {
            return expandAmpKeys(result, translations, visited, depth + 1);
        }

        return result;
    }
}