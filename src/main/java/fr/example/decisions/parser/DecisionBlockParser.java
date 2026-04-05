package fr.example.decisions.parser;

import fr.example.decisions.DecisionDef;

import java.util.List;

/**
 * Adaptateur de parsing pour un bloc decision { ... }.
 */
public final class DecisionBlockParser {

    private DecisionBlockParser() {}

    // 🔥 SIGNATURE ATTENDUE PAR LE CALLER
    public static List<DecisionDef> parse(
            String header,
            List<String> lines
    ) {
        return DecisionParser.parseLines(lines);
    }

    // (optionnel) compatibilité simple
    public static List<DecisionDef> parse(List<String> lines) {
        return DecisionParser.parseLines(lines);
    }
}
