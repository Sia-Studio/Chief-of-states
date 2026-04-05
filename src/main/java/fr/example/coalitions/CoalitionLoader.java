// file: src/main/java/fr/example/coalitions/CoalitionLoader.java
package fr.example.coalitions;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public final class CoalitionLoader {

    private static final Path ROOT =
            Paths.get("resources_ldn", "coalitions");

    private static final ObjectMapper MAPPER =
            new ObjectMapper();

    private CoalitionLoader() {}

    public static void loadAll() {
        List<CoalitionDef> defs = loadAllInternal();
        CoalitionRegistry.registerAll(defs);
        System.out.println("[COALITION] Total loaded = " + defs.size());
    }

    public static List<CoalitionDef> loadAllInternal() {
        List<CoalitionDef> collected = new ArrayList<>();

        if (!Files.exists(ROOT)) {
            System.out.println("[COALITION] No folder: " + ROOT);
            return collected;
        }

        try (var stream = Files.walk(ROOT)) {
            stream
                    .filter(p -> p.toString().endsWith(".json"))
                    .forEach(p -> loadFile(p, collected));
        } catch (Exception e) {
            throw new RuntimeException("❌ Failed to load coalitions", e);
        }

        return collected;
    }

    private static void loadFile(Path file, List<CoalitionDef> out) {
        try (Reader reader = Files.newBufferedReader(file)) {

            JsonNode root = MAPPER.readTree(reader);
            if (root == null) return;

            if (root.isObject() && root.has("coalitions")) {
                JsonNode arr = root.get("coalitions");
                if (arr.isArray()) {
                    for (JsonNode node : arr) {
                        if (node.isObject()) loadSingle(node, file, out);
                    }
                }
                return;
            }

            if (root.isObject()) {
                loadSingle(root, file, out);
            } else if (root.isArray()) {
                for (JsonNode node : root) {
                    if (node.isObject()) loadSingle(node, file, out);
                }
            }

        } catch (Exception e) {
            throw new RuntimeException("❌ Error loading coalitions file: " + file, e);
        }
    }

    private static void loadSingle(JsonNode node, Path source, List<CoalitionDef> out) {
        try {
            CoalitionDef def = MAPPER.treeToValue(node, CoalitionDef.class);

            if (def == null || def.getId() == null || def.getId().isBlank()) {
                System.err.println("[COALITION] Skipped coalition without id in " + source.getFileName());
                return;
            }

            out.add(def);

            System.out.println("[COALITION] Parsed " + def.getId() + " from " + source.getFileName());

        } catch (Exception e) {
            throw new RuntimeException("❌ Failed to parse coalition in " + source, e);
        }
    }
}