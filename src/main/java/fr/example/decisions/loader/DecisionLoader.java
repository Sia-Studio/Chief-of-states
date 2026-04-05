package fr.example.decisions.loader;

import fr.example.decisions.DecisionCategoryDef;
import fr.example.decisions.DecisionDef;
import fr.example.decisions.DecisionService;
import fr.example.decisions.parser.DecisionCategoryParser;
import fr.example.decisions.parser.DecisionParser;

import java.nio.file.*;
import java.util.List;

public final class DecisionLoader {

    private static final Path ROOT =
            Paths.get("resources_ldn", "decisions");

    private DecisionLoader() {}

    public static void loadAll() {

        try {
            Files.walk(ROOT)
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".txt"))
                    .forEach(DecisionLoader::parseFile);

            DecisionService.debugDump();

            DecisionService.getVisibleCategories()
                    .forEach(c ->
                            System.out.println(
                                    "[DECISIONS][VISIBLE] " + c.id
                            )
                    );


        } catch (Exception e) {
            throw new RuntimeException(
                    "Failed loading decisions", e
            );
        }
    }

    private static void parseFile(Path file) {

        try {
            List<String> lines = Files.readAllLines(file);

            // =========================
            // CATEGORIES (0..N) ✅ FIX
            // =========================
            for (DecisionCategoryDef c :
                    DecisionCategoryParser.parseAll(lines)) {

                DecisionService.registerCategory(c);
            }

            // =========================
            // DECISIONS (0..N)
            // =========================
            List<DecisionDef> decisions =
                    DecisionParser.parseLines(lines);

            for (DecisionDef d : decisions) {
                DecisionService.registerDecision(d);
            }

        } catch (Exception e) {
            throw new RuntimeException(
                    "Failed parsing decision file " + file, e
            );
        }
    }
}
