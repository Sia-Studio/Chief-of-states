package fr.example.parser;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Parser générique de fichiers data-driven à blocs.
 *
 * Format supporté :
 * block_name = {
 *     key = value
 *     sub_block = {
 *         key = value
 *     }
 * }
 */
public final class BlockFileParser {

    private BlockFileParser() {}

    /**
     * Parse un fichier en blocs key -> (key/value)
     */
    public static Map<String, Map<String, String>> parse(Path file) {

        try {
            return parseLines(Files.readAllLines(file));
        } catch (Exception e) {
            throw new RuntimeException(
                    "Failed parsing file " + file, e
            );
        }
    }

    /**
     * Parse des lignes en blocs.
     */
    public static Map<String, Map<String, String>> parseLines(
            List<String> lines
    ) {

        Map<String, Map<String, String>> blocks =
                new LinkedHashMap<>();

        String currentBlock = null;
        Map<String, String> currentMap = null;

        Deque<String> blockStack = new ArrayDeque<>();

        for (String raw : lines) {

            String line = raw.trim();

            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }

            // =========================
            // OUVERTURE DE BLOC
            // =========================
            if (line.endsWith("{")) {

                String name =
                        line.substring(0, line.length() - 1)
                                .replace("=", "")
                                .trim();

                blockStack.push(name);

                currentBlock = String.join("_", blockStack);

                currentMap = new LinkedHashMap<>();
                blocks.put(currentBlock, currentMap);
                continue;
            }

            // =========================
            // FERMETURE DE BLOC
            // =========================
            if (line.equals("}")) {

                blockStack.pop();

                if (blockStack.isEmpty()) {
                    currentBlock = null;
                    currentMap = null;
                } else {
                    currentBlock = String.join("_", blockStack);
                    currentMap = blocks.get(currentBlock);
                }
                continue;
            }

            // =========================
            // KEY = VALUE
            // =========================
            if (currentMap != null && line.contains("=")) {

                String[] kv = line.split("=", 2);

                String key = kv[0].trim();
                String value = kv[1]
                        .replace("\"", "")
                        .trim();

                currentMap.put(key, value);
            }
        }

        return blocks;
    }
}
