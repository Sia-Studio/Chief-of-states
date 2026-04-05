// file: src/main/java/fr/example/tools/StateDivider.java
package fr.example.tools;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class StateDivider {

    private static final String STATES_DIR = "resources_ldn/map/states";
    private static final String CANTONS_CSV = "resources_ldn/map/cantons/cantons.csv";
    private static final String OUTPUT_DIR = "resources_ldn/zzz_tools/map/states";

    private static final String DEFAULT_OWNER = "WAN";
    private static final Pattern STATE_ID_PATTERN = Pattern.compile("^state_(\\d+)$");

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT)
            .enable(JsonParser.Feature.ALLOW_COMMENTS)
            .enable(JsonParser.Feature.ALLOW_TRAILING_COMMA);

    private StateDivider() {}

    public static void main(String[] args) {
        try {
            run();
        } catch (Exception e) {
            System.err.println("[StateDivider] ERROR: " + e.getMessage());
            e.printStackTrace(System.err);
        }
    }

    public static void run() throws IOException {
        File statesDir = new File(STATES_DIR);
        File cantonsCsv = new File(CANTONS_CSV);
        File outputDir = new File(OUTPUT_DIR);

        requireDirectory(statesDir, "states");
        requireFile(cantonsCsv, "cantons.csv");

        if (!outputDir.exists() && !outputDir.mkdirs()) {
            throw new IOException("Impossible de créer le dossier de sortie : " + outputDir.getAbsolutePath());
        }

        StateScanResult stateScan = scanExistingStates(statesDir);
        Map<Integer, CantonRow> cantons = loadCantonsFromCsv(cantonsCsv);

        List<CantonRow> selected = new ArrayList<>();
        for (CantonRow canton : cantons.values()) {
            if (stateScan.assignedCantons.contains(canton.id)) {
                continue;
            }
            if (isOceanType(canton.type)) {
                continue;
            }
            selected.add(canton);
        }

        selected.sort(Comparator.comparingInt(c -> c.id));

        if (selected.isEmpty()) {
            System.out.println("[StateDivider] Aucun canton terrestre non affecté trouvé.");
            return;
        }

        int nextStateNumber = stateScan.maxStateNumber + 1;
        int created = 0;

        for (CantonRow canton : selected) {
            String stateId = "state_" + nextStateNumber++;

            Map<String, Object> root = new LinkedHashMap<>();
            root.put("id", stateId);
            root.put("owner", DEFAULT_OWNER);
            root.put("type", "land");
            root.put("cantons", Collections.singletonList(canton.id));
            root.put("population", 1_000_000);
            root.put("legitimate_claim", Collections.singletonList(DEFAULT_OWNER));
            root.put("fragile_claim", Collections.emptyList());

            Map<String, Object> populationType = new LinkedHashMap<>();
            populationType.put("retraités", 10);
            populationType.put("handicapés", 0);
            populationType.put("employés", 0);
            populationType.put("sans-emploi", 80);
            populationType.put("enfants", 10);
            root.put("population_type", populationType);

            File outputFile = new File(outputDir, stateId + ".json");
            MAPPER.writeValue(outputFile, root);

            created++;
            System.out.println("[StateDivider] Created " + stateId + " for canton " + canton.id);
        }

        System.out.println("[StateDivider] OK");
        System.out.println("[StateDivider] Max state id existant : " + stateScan.maxStateNumber);
        System.out.println("[StateDivider] Cantons CSV lus       : " + cantons.size());
        System.out.println("[StateDivider] États créés          : " + created);
        System.out.println("[StateDivider] Dossier sortie       : " + outputDir.getAbsolutePath());
    }

    static Map<Integer, CantonRow> loadCantonsFromCsv(File csvFile) throws IOException {
        Map<Integer, CantonRow> result = new LinkedHashMap<>();

        try (BufferedReader br = Files.newBufferedReader(csvFile.toPath(), StandardCharsets.UTF_8)) {
            String header = br.readLine();
            if (header == null) {
                throw new IOException("CSV vide : " + csvFile.getAbsolutePath());
            }

            String[] headerCols = splitCsv(header);
            Map<String, Integer> index = buildHeaderIndex(headerCols);

            requireColumn(index, "id");
            requireColumn(index, "type");

            String line;
            int lineNo = 1;

            while ((line = br.readLine()) != null) {
                lineNo++;
                line = line.trim();
                if (line.isEmpty()) continue;

                String[] cols = splitCsv(line);

                try {
                    Integer id = getInt(cols, index, "id");
                    String type = getString(cols, index, "type");
                    String name = getOptionalString(cols, index, "name");
                    Integer r = getOptionalInt(cols, index, "r");
                    Integer g = getOptionalInt(cols, index, "g");
                    Integer b = getOptionalInt(cols, index, "b");

                    if (id == null) {
                        System.err.println("[StateDivider] Ligne ignorée (id null) ligne " + lineNo + ": " + line);
                        continue;
                    }

                    result.put(id, new CantonRow(id, normalize(type), name, r, g, b));
                } catch (Exception e) {
                    System.err.println("[StateDivider] Ligne ignorée " + lineNo + ": " + e.getMessage());
                }
            }
        }

        return result;
    }

    private static StateScanResult scanExistingStates(File statesDir) throws IOException {
        StateScanResult result = new StateScanResult();

        File[] files = statesDir.listFiles((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(".json"));
        if (files == null) return result;

        Arrays.sort(files, Comparator.comparing(File::getName));

        for (File file : files) {
            JsonNode root;
            try {
                root = MAPPER.readTree(file);
            } catch (Exception e) {
                System.err.println("[StateDivider] État ignoré: " + file.getName() + " -> " + e.getMessage());
                continue;
            }

            if (root == null || !root.isObject()) continue;

            JsonNode idNode = root.get("id");
            if (idNode != null && idNode.isTextual()) {
                result.maxStateNumber = Math.max(result.maxStateNumber, extractStateNumber(idNode.asText()));
            }

            JsonNode cantonsNode = root.get("cantons");
            if (cantonsNode != null && cantonsNode.isArray()) {
                for (JsonNode c : cantonsNode) {
                    Integer id = asInteger(c);
                    if (id != null) {
                        result.assignedCantons.add(id);
                    }
                }
            }
        }

        return result;
    }

    private static boolean isOceanType(String type) {
        return "ocean".equals(normalize(type));
    }

    private static String[] splitCsv(String line) {
        return line.split(";", -1);
    }

    private static Map<String, Integer> buildHeaderIndex(String[] headerCols) {
        Map<String, Integer> map = new HashMap<>();
        for (int i = 0; i < headerCols.length; i++) {
            map.put(normalize(headerCols[i]), i);
        }
        return map;
    }

    private static void requireColumn(Map<String, Integer> index, String name) throws IOException {
        if (!index.containsKey(normalize(name))) {
            throw new IOException("Colonne obligatoire manquante dans le CSV : " + name);
        }
    }

    private static Integer getInt(String[] cols, Map<String, Integer> index, String col) {
        String s = getString(cols, index, col);
        if (s == null || s.isBlank()) return null;
        return Integer.parseInt(s.trim());
    }

    private static Integer getOptionalInt(String[] cols, Map<String, Integer> index, String col) {
        String s = getOptionalString(cols, index, col);
        if (s == null || s.isBlank()) return null;
        return Integer.parseInt(s.trim());
    }

    private static String getString(String[] cols, Map<String, Integer> index, String col) {
        Integer idx = index.get(normalize(col));
        if (idx == null || idx < 0 || idx >= cols.length) {
            throw new IllegalArgumentException("Colonne introuvable : " + col);
        }
        return cols[idx].trim();
    }

    private static String getOptionalString(String[] cols, Map<String, Integer> index, String col) {
        Integer idx = index.get(normalize(col));
        if (idx == null || idx < 0 || idx >= cols.length) {
            return null;
        }
        return cols[idx].trim();
    }

    private static Integer asInteger(JsonNode node) {
        if (node == null || node.isNull()) return null;
        if (node.isInt() || node.isLong()) return node.asInt();
        if (node.isTextual()) {
            String s = node.asText().trim();
            if (isInteger(s)) return Integer.parseInt(s);
        }
        return null;
    }

    private static boolean isInteger(String s) {
        if (s == null || s.isBlank()) return false;
        for (int i = 0; i < s.length(); i++) {
            if (!Character.isDigit(s.charAt(i))) return false;
        }
        return true;
    }

    private static int extractStateNumber(String id) {
        Matcher m = STATE_ID_PATTERN.matcher(id == null ? "" : id.trim());
        if (!m.matches()) return -1;
        return Integer.parseInt(m.group(1));
    }

    private static String normalize(String s) {
        return s == null ? null : s.trim().toLowerCase(Locale.ROOT);
    }

    private static void requireDirectory(File dir, String label) throws IOException {
        if (!dir.exists() || !dir.isDirectory()) {
            throw new IOException("Dossier " + label + " introuvable : " + dir.getAbsolutePath());
        }
    }

    private static void requireFile(File file, String label) throws IOException {
        if (!file.exists() || !file.isFile()) {
            throw new IOException("Fichier " + label + " introuvable : " + file.getAbsolutePath());
        }
    }

    static final class CantonRow {
        final int id;
        final String type;
        final String name;
        final Integer r;
        final Integer g;
        final Integer b;

        CantonRow(int id, String type, String name, Integer r, Integer g, Integer b) {
            this.id = id;
            this.type = type;
            this.name = name;
            this.r = r;
            this.g = g;
            this.b = b;
        }
    }

    static final class StateScanResult {
        final Set<Integer> assignedCantons = new HashSet<>();
        int maxStateNumber = 0;
    }
}