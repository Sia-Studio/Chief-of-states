// file: src/main/java/org/example/tools/OrphanCantonsLister.java
package fr.example.tools;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Outil exécutable :
 * - détecte les cantons existants
 * - détecte les cantons déjà affectés à un état
 * - génère resources_ldn/zzz_tools/orphans_cantons.txt
 *
 * Format de sortie :
 * - horizontal
 * - max 10 cantons par ligne
 *
 * Hypothèses / stratégie :
 * 1) Les cantons existants sont lus en priorité depuis :
 *    - resources_ldn/map/cantons/cantons.txt
 *    - resources_ldn/map/cantons/cantons.csv
 *    - resources_ldn/map/cantons/cantons_distribution.json
 *
 * 2) Les cantons affectés à un état sont recherchés dans les JSON de states,
 *    de manière tolérante :
 *    - champs tableau : cantons, canton_ids, cantonIds
 *    - champs simples : canton, canton_id, cantonId
 *
 * 3) Si nécessaire, on scanne récursivement les JSON d'états pour récupérer
 *    les IDs présents sous ces clés connues.
 */
public final class OrphanCantonsLister {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final Path RES_ROOT = Paths.get("resources_ldn");
    private static final Path OUTPUT_DIR = RES_ROOT.resolve("zzz_tools");
    private static final Path OUTPUT_FILE = OUTPUT_DIR.resolve("orphans_cantons.txt");

    private static final List<Path> CANTON_SOURCES = List.of(
            RES_ROOT.resolve(Paths.get("map", "cantons", "cantons.txt")),
            RES_ROOT.resolve(Paths.get("map", "cantons", "cantons.csv")),
            RES_ROOT.resolve(Paths.get("map", "cantons", "cantons_distribution.json"))
    );

    private static final List<Path> STATE_DIR_CANDIDATES = List.of(
            RES_ROOT.resolve(Paths.get("map", "states")),
            RES_ROOT.resolve("states")
    );

    private static final Set<String> ARRAY_KEYS = Set.of(
            "cantons", "canton_ids", "cantonIds"
    );

    private static final Set<String> SINGLE_KEYS = Set.of(
            "canton", "canton_id", "cantonId"
    );

    // capte surtout les lignes de type CSV/TXT : id;r;g;b;name;type
    private static final Pattern LEADING_INT_PATTERN = Pattern.compile("^\\s*(\\d+)\\s*[;,\t ].*$");
    private static final Pattern PURE_INT_PATTERN = Pattern.compile("^\\s*(\\d+)\\s*$");

    private OrphanCantonsLister() {
    }

    public static void main(String[] args) {
        try {
            Set<Integer> allCantons = loadAllExistingCantons();
            Set<Integer> assignedCantons = loadAssignedCantonsFromStates();

            TreeSet<Integer> orphans = new TreeSet<>(allCantons);
            orphans.removeAll(assignedCantons);

            writeOutput(orphans, allCantons.size(), assignedCantons.size());

            System.out.println("[ORPHAN_CANTONS] Total cantons existants : " + allCantons.size());
            System.out.println("[ORPHAN_CANTONS] Total cantons affectés   : " + assignedCantons.size());
            System.out.println("[ORPHAN_CANTONS] Total cantons orphelins  : " + orphans.size());
            System.out.println("[ORPHAN_CANTONS] Fichier généré : " + OUTPUT_FILE.toAbsolutePath());
        } catch (Exception e) {
            System.err.println("[ORPHAN_CANTONS] Erreur : " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static Set<Integer> loadAllExistingCantons() throws IOException {
        LinkedHashSet<Integer> ids = new LinkedHashSet<>();

        for (Path source : CANTON_SOURCES) {
            if (!Files.exists(source)) {
                continue;
            }

            String fileName = source.getFileName().toString().toLowerCase(Locale.ROOT);
            if (fileName.endsWith(".json")) {
                ids.addAll(readCantonsFromJsonSource(source));
            } else {
                ids.addAll(readCantonsFromTextSource(source));
            }
        }

        if (ids.isEmpty()) {
            throw new IOException(
                    "Impossible de trouver des cantons existants. " +
                            "Vérifie les sources : " + CANTON_SOURCES
            );
        }

        return ids;
    }

    private static Set<Integer> readCantonsFromTextSource(Path path) throws IOException {
        LinkedHashSet<Integer> out = new LinkedHashSet<>();

        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        for (String raw : lines) {
            if (raw == null) continue;

            String line = raw.trim();
            if (line.isEmpty()) continue;
            if (line.startsWith("#")) continue;

            // Ignore header type "id;r;g;b;name;type"
            String lower = line.toLowerCase(Locale.ROOT);
            if (lower.startsWith("id;") || lower.startsWith("id,")) {
                continue;
            }

            Matcher m1 = LEADING_INT_PATTERN.matcher(line);
            if (m1.matches()) {
                out.add(parseSafeInt(m1.group(1)));
                continue;
            }

            Matcher m2 = PURE_INT_PATTERN.matcher(line);
            if (m2.matches()) {
                out.add(parseSafeInt(m2.group(1)));
            }
        }

        return out;
    }

    private static Set<Integer> readCantonsFromJsonSource(Path path) throws IOException {
        LinkedHashSet<Integer> out = new LinkedHashSet<>();
        JsonNode root = MAPPER.readTree(path.toFile());

        if (root == null || root.isNull()) {
            return out;
        }

        // Cas 1 : cantons_distribution.json => clés = cantonId
        if (root.isObject()) {
            Iterator<String> fieldNames = root.fieldNames();
            while (fieldNames.hasNext()) {
                String key = fieldNames.next();
                Integer id = tryParseInt(key);
                if (id != null) {
                    out.add(id);
                }
            }
        }

        // Cas fallback : scan récursif
        collectAllIntegersRecursively(root, out);

        return out;
    }

    private static Set<Integer> loadAssignedCantonsFromStates() throws IOException {
        LinkedHashSet<Integer> assigned = new LinkedHashSet<>();

        Path statesDir = findFirstExistingDirectory(STATE_DIR_CANDIDATES);
        if (statesDir == null) {
            throw new IOException(
                    "Aucun dossier d'états trouvé. Chemins testés : " + STATE_DIR_CANDIDATES
            );
        }

        try (var stream = Files.walk(statesDir)) {
            stream.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".json"))
                    .forEach(p -> {
                        try {
                            JsonNode root = MAPPER.readTree(p.toFile());
                            collectAssignedCantonsFromStateJson(root, assigned);
                        } catch (Exception e) {
                            System.err.println("[ORPHAN_CANTONS] JSON state ignoré (erreur) : " + p + " -> " + e.getMessage());
                        }
                    });
        }

        return assigned;
    }

    private static void collectAssignedCantonsFromStateJson(JsonNode node, Set<Integer> out) {
        if (node == null || node.isNull()) {
            return;
        }

        if (node.isObject()) {
            Iterator<Map.Entry<String, JsonNode>> fields = node.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> entry = fields.next();
                String key = entry.getKey();
                JsonNode value = entry.getValue();

                if (ARRAY_KEYS.contains(key) && value.isArray()) {
                    for (JsonNode child : value) {
                        Integer id = extractInt(child);
                        if (id != null) {
                            out.add(id);
                        }
                    }
                    continue;
                }

                if (SINGLE_KEYS.contains(key)) {
                    Integer id = extractInt(value);
                    if (id != null) {
                        out.add(id);
                    }
                    continue;
                }

                collectAssignedCantonsFromStateJson(value, out);
            }
            return;
        }

        if (node.isArray()) {
            for (JsonNode child : node) {
                collectAssignedCantonsFromStateJson(child, out);
            }
        }
    }

    private static void collectAllIntegersRecursively(JsonNode node, Set<Integer> out) {
        if (node == null || node.isNull()) {
            return;
        }

        if (node.isInt() || node.isLong() || node.isTextual()) {
            Integer id = extractInt(node);
            if (id != null) {
                out.add(id);
            }
            return;
        }

        if (node.isArray()) {
            for (JsonNode child : node) {
                collectAllIntegersRecursively(child, out);
            }
            return;
        }

        if (node.isObject()) {
            Iterator<Map.Entry<String, JsonNode>> it = node.fields();
            while (it.hasNext()) {
                Map.Entry<String, JsonNode> e = it.next();

                Integer keyId = tryParseInt(e.getKey());
                if (keyId != null) {
                    out.add(keyId);
                }

                collectAllIntegersRecursively(e.getValue(), out);
            }
        }
    }

    private static void writeOutput(SortedSet<Integer> orphans, int totalCantons, int totalAssigned) throws IOException {
        Files.createDirectories(OUTPUT_DIR);
        if (!Files.exists(OUTPUT_FILE)) {
            Files.createFile(OUTPUT_FILE);
        }

        try (BufferedWriter w = Files.newBufferedWriter(
                OUTPUT_FILE,
                StandardCharsets.UTF_8,
                StandardOpenOption.TRUNCATE_EXISTING
        )) {
            w.write("Orphan cantons");
            w.newLine();
            w.write("Total existing: " + totalCantons);
            w.newLine();
            w.write("Total assigned: " + totalAssigned);
            w.newLine();
            w.write("Total orphans : " + orphans.size());
            w.newLine();
            w.newLine();

            if (orphans.isEmpty()) {
                w.write("No orphan canton found.");
                w.newLine();
                return;
            }

            int i = 0;
            for (Integer id : orphans) {
                w.write(String.valueOf(id));
                i++;

                boolean endOfLine = (i % 10 == 0);
                boolean last = (i == orphans.size());

                if (!last) {
                    w.write(" ");
                }

                if (endOfLine) {
                    w.newLine();
                }
            }

            if (orphans.size() % 10 != 0) {
                w.newLine();
            }
        }
    }

    private static Path findFirstExistingDirectory(List<Path> candidates) {
        for (Path p : candidates) {
            if (Files.isDirectory(p)) {
                return p;
            }
        }
        return null;
    }

    private static Integer extractInt(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }

        if (node.isInt() || node.isLong()) {
            int value = node.asInt();
            return value >= 0 ? value : null;
        }

        if (node.isTextual()) {
            return tryParseInt(node.asText());
        }

        return null;
    }

    private static Integer tryParseInt(String s) {
        if (s == null) return null;
        String v = s.trim();
        if (v.isEmpty()) return null;
        try {
            int parsed = Integer.parseInt(v);
            return parsed >= 0 ? parsed : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static int parseSafeInt(String s) {
        Integer value = tryParseInt(s);
        if (value == null) {
            throw new IllegalArgumentException("Valeur entière invalide : " + s);
        }
        return value;
    }
}