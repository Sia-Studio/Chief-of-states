package fr.example.decisions.parser;

import fr.example.decisions.DecisionCategoryDef;

import java.util.List;

/**
 * Adaptateur de parsing pour un bloc category { ... }.
 */
public final class DecisionCategoryBlockParser {

    private DecisionCategoryBlockParser() {}

    // 🔥 SIGNATURE ATTENDUE PAR LE CALLER
    public static DecisionCategoryDef parse(
            String header,
            List<String> lines
    ) {
        return DecisionCategoryParser.parseLines(lines);
    }

    // (optionnel) compatibilité simple
    public static DecisionCategoryDef parse(List<String> lines) {
        return DecisionCategoryParser.parseLines(lines);
    }
}
