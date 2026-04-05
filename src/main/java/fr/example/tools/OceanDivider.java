// file: src/main/java/fr/example/tools/OceanDivider.java
package fr.example.tools;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class OceanDivider {

    private static final String STATES_DIR = "resources_ldn/map/states";
    private static final String CANTONS_CSV = "resources_ldn/map/cantons/cantons.csv";
    private static final String OUTPUT_DIR = "resources_ldn/zzz_tools/map/states";

    private static final Pattern STATE_ID_PATTERN = Pattern.compile("^state_(\\d+)$");

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT)
            .enable(JsonParser.Feature.ALLOW_COMMENTS)
            .enable(JsonParser.Feature.ALLOW_TRAILING_COMMA);

    private OceanDivider() {}

    public static void main(String[] args) {
        try {
            run();
        } catch (Exception e) {
            System.err.println("[OceanDivider] ERROR: " + e.getMessage());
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
        Map<Integer, StateDivider.CantonRow> cantons = StateDivider.loadCantonsFromCsv(cantonsCsv);

        List<StateDivider.CantonRow> selected = new ArrayList<>();
        for (StateDivider.CantonRow canton : cantons.values()) {
            if (stateScan.assignedCantons.contains(canton.id)) {
                continue;
            }
            if (!isOceanType(canton.type)) {
                continue;
            }
            selected.add(canton);
        }

        selected.sort(Comparator.comparingInt(c -> c.id));

        if (selected.isEmpty()) {
            System.out.println("[OceanDivider] Aucun canton ocean non affecté trouvé.");
            return;
        }

        int nextStateNumber = stateScan.maxStateNumber + 1;
        int created = 0;

        for (StateDivider.CantonRow canton : selected) {
            String stateId = "state_" + nextStateNumber++;

            Map<String, Object> root = new LinkedHashMap<>();
            root.put("id", stateId);
            root.put("type", "ocean");
            root.put("cantons", Collections.singletonList(canton.id));

            File outputFile = new File(outputDir, stateId + ".json");
            MAPPER.writeValue(outputFile, root);

            created++;
            System.out.println("[OceanDivider] Created " + stateId + " for canton " + canton.id);
        }

        System.out.println("[OceanDivider] OK");
        System.out.println("[OceanDivider] Max state id existant : " + stateScan.maxStateNumber);
        System.out.println("[OceanDivider] Cantons CSV lus       : " + cantons.size());
        System.out.println("[OceanDivider] États créés          : " + created);
        System.out.println("[OceanDivider] Dossier sortie       : " + outputDir.getAbsolutePath());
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
                System.err.println("[OceanDivider] État ignoré: " + file.getName() + " -> " + e.getMessage());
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
        return "ocean".equals(type == null ? null : type.trim().toLowerCase(Locale.ROOT));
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

    static final class StateScanResult {
        final Set<Integer> assignedCantons = new HashSet<>();
        int maxStateNumber = 0;
    }
}