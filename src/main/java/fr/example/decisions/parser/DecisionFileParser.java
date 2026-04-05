package fr.example.decisions.parser;

import fr.example.decisions.DecisionCategoryDef;
import fr.example.decisions.DecisionDef;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public final class DecisionFileParser {

    private DecisionFileParser() {}

    public static Result parse(Path file) {

        try {
            List<String> lines = Files.readAllLines(file);

            Map<String, List<String>> blocks = new LinkedHashMap<>();

            String currentKey = null;
            StringBuilder currentBlock = null;
            int braceDepth = 0;

            for (String raw : lines) {

                String line = raw.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;

                if (line.endsWith("{")) {
                    currentKey = line.substring(0, line.length() - 1).trim();
                    currentBlock = new StringBuilder();
                    braceDepth = 1;
                    continue;
                }

                if (currentBlock != null) {
                    if (line.contains("{")) braceDepth++;
                    if (line.contains("}")) braceDepth--;

                    if (braceDepth == 0) {
                        blocks
                                .computeIfAbsent(currentKey, k -> new ArrayList<>())
                                .add(currentBlock.toString());
                        currentBlock = null;
                        currentKey = null;
                        continue;
                    }

                    currentBlock.append(line).append("\n");
                }
            }

            List<DecisionCategoryDef> categories = new ArrayList<>();
            List<DecisionDef> decisions = new ArrayList<>();

            for (var e : blocks.entrySet()) {

                if (e.getKey().startsWith("category")) {

                    DecisionCategoryDef def =
                            DecisionCategoryBlockParser.parse(
                                    e.getKey(),
                                    e.getValue()
                            );

                    if (def != null) {
                        categories.add(def); // ✅ FIX ICI
                    }
                }

                if (e.getKey().startsWith("decision")) {
                    decisions.addAll(
                            DecisionBlockParser.parse(
                                    e.getKey(),
                                    e.getValue()
                            )
                    );
                }
            }

            return new Result(categories, decisions);

        } catch (Exception e) {
            throw new RuntimeException(
                    "Failed parsing decision file " + file, e
            );
        }
    }

    // =========================
    // RESULT
    // =========================
    public record Result(
            List<DecisionCategoryDef> categories,
            List<DecisionDef> decisions
    ) {}
}
