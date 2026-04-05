// file: src/main/java/fr/example/tools/StatesAnomalyChecker.java
package fr.example.tools;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public final class StatesAnomalyChecker {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final Path RES_ROOT = Paths.get("resources_ldn");
    private static final Path OUTPUT_DIR = RES_ROOT.resolve("zzz_tools");
    private static final Path OUTPUT_FILE = OUTPUT_DIR.resolve("states_anomalies.txt");

    private static final List<Path> STATE_DIR_CANDIDATES = List.of(
            RES_ROOT.resolve(Paths.get("map", "states")),
            RES_ROOT.resolve("states")
    );

    private static final Set<String> ALLOWED_TYPES = Set.of(
            "land", "ocean", "lake"
    );

    private static final Set<String> WATER_TYPES = Set.of(
            "ocean", "lake"
    );

    private static final List<String> REQUIRED_POPULATION_KEYS = List.of(
            "retraités",
            "handicapés",
            "employés",
            "sans-emploi",
            "enfants"
    );

    private StatesAnomalyChecker() {}

    public static void main(String[] args) {
        try {
            Path statesDir = findFirstExistingDirectory(STATE_DIR_CANDIDATES);
            if (statesDir == null) {
                throw new IOException("Aucun dossier de states trouvé. Testés : " + STATE_DIR_CANDIDATES);
            }

            Files.createDirectories(OUTPUT_DIR);
            if (!Files.exists(OUTPUT_FILE)) {
                Files.createFile(OUTPUT_FILE);
            }

            List<StateReport> reports = new ArrayList<>();
            Map<String, List<StateReport>> reportsByStateId = new LinkedHashMap<>();
            Map<Integer, List<String>> statesByCanton = new TreeMap<>();

            try (var stream = Files.walk(statesDir)) {
                stream.filter(Files::isRegularFile)
                        .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".json"))
                        .sorted()
                        .forEach(path -> {
                            try {
                                StateReport report = analyzeStateFile(path, statesByCanton);
                                reports.add(report);

                                if (report.stateId != null && !report.stateId.isBlank()) {
                                    reportsByStateId
                                            .computeIfAbsent(report.stateId, k -> new ArrayList<>())
                                            .add(report);
                                }
                            } catch (Exception e) {
                                StateReport error = new StateReport(path);
                                error.addError("Impossible de lire/parser le fichier : " + e.getMessage());
                                reports.add(error);
                            }
                        });
            }

            addCrossFileChecks(reports, reportsByStateId, statesByCanton);
            writeReport(reports, statesDir);

            long filesCount = reports.size();
            long filesWithErrors = reports.stream().filter(StateReport::hasErrors).count();
            long totalErrors = reports.stream().mapToLong(r -> r.errors.size()).sum();

            System.out.println("[STATE_CHECK] Dossier scanné          : " + statesDir.toAbsolutePath());
            System.out.println("[STATE_CHECK] Fichiers analysés       : " + filesCount);
            System.out.println("[STATE_CHECK] Fichiers avec anomalies : " + filesWithErrors);
            System.out.println("[STATE_CHECK] Total anomalies         : " + totalErrors);
            System.out.println("[STATE_CHECK] Rapport généré          : " + OUTPUT_FILE.toAbsolutePath());

        } catch (Exception e) {
            System.err.println("[STATE_CHECK] Erreur : " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static StateReport analyzeStateFile(Path path, Map<Integer, List<String>> statesByCanton) throws IOException {
        StateReport report = new StateReport(path);

        JsonNode root = MAPPER.readTree(path.toFile());
        if (root == null || !root.isObject()) {
            report.addError("Le JSON racine doit être un objet.");
            return report;
        }

        String stateId = textOrNull(root.get("id"));
        report.stateId = stateId;
        if (isBlank(stateId)) {
            report.addError("Champ 'id' manquant ou vide.");
        }

        String type = normalizeType(textOrNull(root.get("type")));
        if (isBlank(type)) {
            report.addError("Champ 'type' manquant ou vide.");
        } else if (!ALLOWED_TYPES.contains(type)) {
            report.addError("Champ 'type' invalide : '" + type + "' (autorisés: " + ALLOWED_TYPES + ").");
        }

        boolean isWater = WATER_TYPES.contains(type);

        JsonNode cantonsNode = root.get("cantons");
        LinkedHashSet<Integer> uniqueCantons = new LinkedHashSet<>();

        if (cantonsNode == null) {
            report.addError("Champ 'cantons' manquant.");
        } else if (!cantonsNode.isArray()) {
            report.addError("Champ 'cantons' doit être un tableau.");
        } else {
            if (cantonsNode.isEmpty()) {
                report.addError("Champ 'cantons' vide.");
            }

            Set<Integer> duplicatesInSameState = new TreeSet<>();
            for (JsonNode c : cantonsNode) {
                Integer cantonId = extractInt(c);
                if (cantonId == null) {
                    report.addError("Valeur invalide dans 'cantons' : " + c);
                    continue;
                }
                if (!uniqueCantons.add(cantonId)) {
                    duplicatesInSameState.add(cantonId);
                }
            }

            report.referencedCantons.addAll(uniqueCantons);

            if (!duplicatesInSameState.isEmpty()) {
                report.addError("Doublons dans 'cantons' : " + duplicatesInSameState);
            }

            String effectiveStateId = !isBlank(stateId) ? stateId : path.getFileName().toString();
            for (Integer cantonId : uniqueCantons) {
                statesByCanton.computeIfAbsent(cantonId, k -> new ArrayList<>()).add(effectiveStateId);
            }
        }

        if (!isWater) {
            checkLandSpecificFields(root, report);
        }

        return report;
    }

    private static void checkLandSpecificFields(JsonNode root, StateReport report) {
        String owner = textOrNull(root.get("owner"));
        if (isBlank(owner)) {
            report.addError("Champ 'owner' manquant ou vide pour un state land.");
        }

        JsonNode populationNode = root.get("population");
        if (populationNode == null) {
            report.addError("Champ 'population' manquant pour un state land.");
        } else if (!populationNode.isNumber()) {
            report.addError("Champ 'population' doit être numérique.");
        } else if (populationNode.asLong() < 0) {
            report.addError("Champ 'population' négatif : " + populationNode.asLong());
        }

        JsonNode populationTypeNode = root.get("population_type");
        if (populationTypeNode == null) {
            report.addError("Champ 'population_type' manquant pour un state land.");
        } else if (!populationTypeNode.isObject()) {
            report.addError("Champ 'population_type' doit être un objet.");
        } else {
            int sum = 0;

            for (String key : REQUIRED_POPULATION_KEYS) {
                JsonNode v = populationTypeNode.get(key);
                if (v == null) {
                    report.addError("population_type : clé manquante '" + key + "'.");
                    continue;
                }
                if (!v.isNumber()) {
                    report.addError("population_type['" + key + "'] doit être numérique.");
                    continue;
                }
                int value = v.asInt();
                if (value < 0) {
                    report.addError("population_type['" + key + "'] négatif : " + value);
                }
                sum += value;
            }

            Iterator<String> names = populationTypeNode.fieldNames();
            List<String> unknownKeys = new ArrayList<>();
            while (names.hasNext()) {
                String name = names.next();
                if (!REQUIRED_POPULATION_KEYS.contains(name)) {
                    unknownKeys.add(name);
                }
            }
            if (!unknownKeys.isEmpty()) {
                report.addWarning("Clés supplémentaires dans population_type : " + unknownKeys);
            }
        }

        checkStringArray(root, "legitimate_claim", report, false);
        checkStringArray(root, "fragile_claim", report, false);
    }

    private static void addCrossFileChecks(
            List<StateReport> reports,
            Map<String, List<StateReport>> reportsByStateId,
            Map<Integer, List<String>> statesByCanton
    ) {
        for (Map.Entry<String, List<StateReport>> e : reportsByStateId.entrySet()) {
            List<StateReport> sameIdReports = e.getValue();
            if (sameIdReports.size() <= 1) {
                continue;
            }

            for (StateReport current : sameIdReports) {
                List<String> otherFiles = new ArrayList<>();
                for (StateReport other : sameIdReports) {
                    if (other == current) continue;
                    otherFiles.add(other.file.getFileName().toString());
                }

                current.addError(
                        "ID d'état dupliqué '" + current.stateId
                                + "' dans le fichier courant '"
                                + current.file.getFileName()
                                + "'. Autres fichiers utilisant le même id : "
                                + otherFiles
                );
            }
        }

        for (Map.Entry<Integer, List<String>> e : statesByCanton.entrySet()) {
            if (e.getValue().size() > 1) {
                Integer cantonId = e.getKey();
                List<String> stateIds = e.getValue();
                String msg = "Canton " + cantonId + " affecté à plusieurs états : " + stateIds;
                for (StateReport r : reports) {
                    if (r.referencesCanton(cantonId)) {
                        r.addError(msg);
                    }
                }
            }
        }
    }

    private static void writeReport(List<StateReport> reports, Path statesDir) throws IOException {
        reports.sort(Comparator.comparing(r -> r.file.toString()));

        long filesCount = reports.size();
        long filesWithErrors = reports.stream().filter(StateReport::hasErrors).count();
        long totalErrors = reports.stream().mapToLong(r -> r.errors.size()).sum();
        long totalWarnings = reports.stream().mapToLong(r -> r.warnings.size()).sum();

        try (BufferedWriter w = Files.newBufferedWriter(
                OUTPUT_FILE,
                StandardCharsets.UTF_8,
                StandardOpenOption.TRUNCATE_EXISTING
        )) {
            w.write("States anomalies report");
            w.newLine();
            w.write("Directory          : " + statesDir.toAbsolutePath());
            w.newLine();
            w.write("Files analyzed     : " + filesCount);
            w.newLine();
            w.write("Files with errors  : " + filesWithErrors);
            w.newLine();
            w.write("Total errors       : " + totalErrors);
            w.newLine();
            w.write("Total warnings     : " + totalWarnings);
            w.newLine();
            w.newLine();

            for (StateReport r : reports) {
                if (!r.hasErrors() && !r.hasWarnings()) {
                    continue;
                }

                w.write("============================================================");
                w.newLine();
                w.write("File     : " + r.file);
                w.newLine();
                w.write("State ID : " + (r.stateId == null ? "<missing>" : r.stateId));
                w.newLine();

                if (!r.errors.isEmpty()) {
                    w.write("Errors:");
                    w.newLine();
                    for (String err : r.errors) {
                        w.write(" - " + err);
                        w.newLine();
                    }
                }

                if (!r.warnings.isEmpty()) {
                    w.write("Warnings:");
                    w.newLine();
                    for (String warn : r.warnings) {
                        w.write(" - " + warn);
                        w.newLine();
                    }
                }

                w.newLine();
            }

            if (filesWithErrors == 0 && totalWarnings == 0) {
                w.write("No anomaly found.");
                w.newLine();
            }
        }
    }

    private static void checkStringArray(JsonNode root, String fieldName, StateReport report, boolean required) {
        JsonNode node = root.get(fieldName);

        if (node == null) {
            if (required) {
                report.addError("Champ '" + fieldName + "' manquant.");
            }
            return;
        }

        if (!node.isArray()) {
            report.addError("Champ '" + fieldName + "' doit être un tableau.");
            return;
        }

        for (JsonNode child : node) {
            if (!child.isTextual() || child.asText().trim().isEmpty()) {
                report.addError("Champ '" + fieldName + "' contient une valeur invalide : " + child);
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

    private static String textOrNull(JsonNode node) {
        if (node == null || node.isNull()) return null;
        return node.asText();
    }

    private static String normalizeType(String s) {
        return s == null ? null : s.trim().toLowerCase(Locale.ROOT);
    }

    private static Integer extractInt(JsonNode node) {
        if (node == null || node.isNull()) return null;
        if (node.isInt() || node.isLong()) return node.asInt();
        if (node.isTextual()) {
            try {
                return Integer.parseInt(node.asText().trim());
            } catch (Exception ignored) {
                return null;
            }
        }
        return null;
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static final class StateReport {
        private final Path file;
        private String stateId;
        private final List<String> errors = new ArrayList<>();
        private final List<String> warnings = new ArrayList<>();
        private final Set<Integer> referencedCantons = new HashSet<>();

        private StateReport(Path file) {
            this.file = file;
        }

        private void addError(String msg) {
            errors.add(msg);
        }

        private void addWarning(String msg) {
            warnings.add(msg);
        }

        private boolean hasErrors() {
            return !errors.isEmpty();
        }

        private boolean hasWarnings() {
            return !warnings.isEmpty();
        }

        private boolean referencesCanton(int cantonId) {
            return referencedCantons.contains(cantonId);
        }
    }
}