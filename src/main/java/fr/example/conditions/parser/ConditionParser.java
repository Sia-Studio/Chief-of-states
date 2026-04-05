package fr.example.conditions.parser;

import fr.example.conditions.ConditionNode;

/**
 * Parser minimal de conditions Dedda.
 *
 * ⚠️ Version actuelle :
 * - Toutes les conditions retournent TRUE
 * - API prête pour extension HOI4-like
 */
public final class ConditionParser {

    private ConditionParser() {}

    /**
     * Parsing simple key = value
     */
    public static ConditionNode parse(String key, String value) {

        // ⚠️ TEMPORAIRE
        // Toutes les conditions sont considérées vraies
        return ctx -> true;
    }

    /**
     * 🔥 NOUVEAU — Parsing de bloc { ... }
     * Utilisé par décisions & catégories.
     *
     * @param block contenu brut du bloc
     */
    public static ConditionNode parseBlock(String block) {

        if (block == null || block.isBlank()) {
            return ctx -> true;
        }

        // ⚠️ TEMPORAIRE :
        // Tant que le vrai moteur de conditions n’est pas branché
        return ctx -> true;
    }
}
