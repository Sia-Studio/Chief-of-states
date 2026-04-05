// file: src/main/java/fr/example/tools/CantonsAutoAdderTool.java
package fr.example.tools;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * CantonsAutoAdderTool — COS WM
 *
 * FIX IMPORTANT (demandé) :
 * ✅ Ne réécrit PLUS cantons.csv en entier -> APPEND ONLY
 * ✅ Donc conserve toutes les lignes "exemple"/commentaires/header déjà présentes
 *
 * Objectif :
 * 1) Scanner cantons.bmp -> récupérer tous les RGB présents
 * 2) Charger cantons.csv -> id;r;g;b;name;type (mais on conserve le fichier tel quel)
 * 3) Pour chaque RGB présent dans le BMP mais absent du CSV :
 *    - assigner un nouvel id (maxId+1)
 *    - APPEND une nouvelle ligne dans cantons.csv
 *    - ajouter une entrée vide dans cantons_distribution.json
 *    - ajouter l'id dans cantons_states_info.json (state group)
 *
 * Fichiers :
 * - resources_ldn/map/cantons/cantons.bmp
 * - resources_ldn/map/cantons/cantons.csv
 * - resources_ldn/map/cantons/cantons_distribution.json
 * - resources_ldn/zzz_tools/cantons_states_info.json
 *
 * CLI (optionnel) :
 *   --name Yamania
 *   --type land|ocean|lake
 *   --state state_1234   (sinon "pending_state")
 */
public final class CantonsAutoAdderTool {

    // =========================
    // PATHS
    // =========================
    private static final Path BMP =
            Paths.get("resources_ldn", "map", "cantons", "cantons.bmp");

    private static final Path CSV =
            Paths.get("resources_ldn", "map", "cantons", "cantons.csv");

    private static final Path DIST =
            Paths.get("resources_ldn", "map", "cantons", "cantons_distribution.json");

    private static final Path STATES_INFO =
            Paths.get("resources_ldn", "zzz_tools", "cantons_states_info.json");

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private CantonsAutoAdderTool() {}

    // =========================
    // MAIN
    // =========================
    public static void main(String[] args) throws Exception {

        Args a = Args.parse(args);

        System.out.println("[CANTON][TOOL] start");
        System.out.println("[CANTON][TOOL] name=" + a.defaultName + " type=" + a.defaultType + " stateGroup=" + a.stateGroup);

        if (!Files.exists(BMP)) {
            System.err.println("[CANTON][TOOL] Missing BMP: " + BMP.toAbsolutePath());
            return;
        }

        // 1) scan BMP RGBs
        Set<Integer> bmpRgbs = scanBmpRgbs(BMP);
        System.out.println("[CANTON][TOOL] bmp unique rgbs=" + bmpRgbs.size());

        // 2) load CSV mapping (read-only parse)
        CsvData csvData = loadCantonsCsvReadOnly(CSV);
        System.out.println("[CANTON][TOOL] csv parsed entries=" + csvData.countEntries
                + " maxId=" + csvData.maxId
                + " uniqueRgbs=" + csvData.rgbToId.size());

        // 3) detect missing RGBs
        List<Integer> newRgbs = new ArrayList<>();
        for (int rgb : bmpRgbs) {
            if (!csvData.rgbToId.containsKey(rgb)) {
                newRgbs.add(rgb);
            }
        }
        newRgbs.sort(Integer::compareTo);
        System.out.println("[CANTON][TOOL] new rgbs to add=" + newRgbs.size());

        if (newRgbs.isEmpty()) {
            System.out.println("[CANTON][TOOL] Nothing to add. Done.");
            return;
        }

        // 4) create new entries (new IDs)
        List<Integer> newCantonIds = new ArrayList<>();
        List<CantonCsvEntry> createdEntries = new ArrayList<>();

        int nextId = csvData.maxId + 1;

        for (int rgb : newRgbs) {

            int r = (rgb >> 16) & 0xFF;
            int g = (rgb >> 8) & 0xFF;
            int b = rgb & 0xFF;

            int id = nextId++;
            newCantonIds.add(id);

            CantonCsvEntry e = new CantonCsvEntry(
                    id, r, g, b,
                    a.defaultName,
                    a.defaultType
            );

            createdEntries.add(e);

            System.out.println("[CANTON][TOOL][ADD] id=" + id + " rgb=" + r + "," + g + "," + b
                    + " name=" + a.defaultName + " type=" + a.defaultType);
        }

        // ✅ 5) APPEND entries to CSV (do NOT rewrite file)
        appendCantonsCsv(CSV, createdEntries);

        // 6) merge distribution
        mergeCantonsDistribution(DIST, newCantonIds);

        // 7) merge states info group
        mergeCantonsStatesInfo(STATES_INFO, a.stateGroup, newCantonIds);

        System.out.println("[CANTON][TOOL] done. added=" + newCantonIds.size());
    }

    // =================================================
    // BMP scan
    // =================================================
    private static Set<Integer> scanBmpRgbs(Path bmpPath) throws Exception {
        BufferedImage img = ImageIO.read(bmpPath.toFile());
        int w = img.getWidth();
        int h = img.getHeight();

        Set<Integer> rgbs = new HashSet<>(Math.max(16, w * h / 64));

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = img.getRGB(x, y) & 0xFFFFFF;
                rgbs.add(rgb);
            }
        }
        return rgbs;
    }

    // =================================================
    // CSV (read-only parse) + APPEND writer
    // =================================================
    private static final class CsvData {
        final Map<Integer, Integer> rgbToId = new HashMap<>(); // rgb24 -> id
        int maxId = 0;
        int countEntries = 0;
    }

    private static final class CantonCsvEntry {
        final int id;
        final int r, g, b;
        final String name;
        final String type;

        CantonCsvEntry(int id, int r, int g, int b, String name, String type) {
            this.id = id;
            this.r = clampByte(r);
            this.g = clampByte(g);
            this.b = clampByte(b);
            this.name = (name == null) ? "" : name.trim();
            this.type = normalizeType(type);
        }

        int rgb24() {
            return ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
        }

        String toCsvLine() {
            return id + ";" + r + ";" + g + ";" + b + ";" + name + ";" + type;
        }
    }

    private static CsvData loadCantonsCsvReadOnly(Path csvPath) throws Exception {
        CsvData out = new CsvData();

        if (!Files.exists(csvPath)) {
            System.out.println("[CANTON][TOOL] cantons.csv missing -> will create: " + csvPath.toAbsolutePath());
            return out;
        }

        List<String> lines = Files.readAllLines(csvPath, StandardCharsets.UTF_8);

        for (String line : lines) {
            if (line == null) continue;
            String t = line.trim();
            if (t.isEmpty()) continue;
            if (t.startsWith("#") || t.startsWith("//")) continue;

            // accepte header, ignore
            String low = t.toLowerCase(Locale.ROOT);
            if (low.startsWith("id;")) continue;

            String[] p = t.split(";");
            if (p.length < 4) continue;

            Integer id = parseIntSafe(p[0]);
            Integer r = parseIntSafe(p[1]);
            Integer g = parseIntSafe(p[2]);
            Integer b = parseIntSafe(p[3]);
            if (id == null || r == null || g == null || b == null) continue;
            if (id <= 0) continue;

            int rgb = ((clampByte(r) & 0xFF) << 16) | ((clampByte(g) & 0xFF) << 8) | (clampByte(b) & 0xFF);

            // RGB duplicate detection
            Integer prevId = out.rgbToId.putIfAbsent(rgb, id);
            if (prevId != null && prevId != id) {
                System.err.println("[CANTON][TOOL][CSV] RGB duplicate rgb=" + rgbToString(rgb)
                        + " ids=" + prevId + " and " + id + " (keeping first)");
            }

            out.maxId = Math.max(out.maxId, id);
            out.countEntries++;
        }

        return out;
    }

    private static void appendCantonsCsv(Path csvPath, List<CantonCsvEntry> newEntries) throws Exception {

        if (newEntries == null || newEntries.isEmpty()) {
            System.out.println("[CANTON][TOOL] appendCantonsCsv: nothing");
            return;
        }

        Files.createDirectories(csvPath.getParent());

        boolean exists = Files.exists(csvPath);

        // ✅ IMPORTANT: append only
        OpenOption[] opts = exists
                ? new OpenOption[]{StandardOpenOption.APPEND}
                : new OpenOption[]{StandardOpenOption.CREATE, StandardOpenOption.APPEND};

        try (BufferedWriter bw = Files.newBufferedWriter(csvPath, StandardCharsets.UTF_8, opts)) {

            // si fichier n'existait pas : on peut écrire un header safe (optionnel)
            if (!exists) {
                bw.write("id;r;g;b;name;type");
                bw.newLine();
            }

            for (CantonCsvEntry e : newEntries) {
                if (e == null) continue;
                bw.write(e.toCsvLine());
                bw.newLine();
            }
        }

        System.out.println("[CANTON][TOOL] appended " + newEntries.size() + " cantons to csv file=" + csvPath.toAbsolutePath());
    }

    // =================================================
    // cantons_distribution.json merge
    // =================================================
    private static void mergeCantonsDistribution(Path distPath, List<Integer> newCantonIds) throws Exception {

        Files.createDirectories(distPath.getParent());

        ObjectNode root;
        if (Files.exists(distPath)) {
            root = (ObjectNode) MAPPER.readTree(distPath.toFile());
            if (root == null) root = MAPPER.createObjectNode();
        } else {
            root = MAPPER.createObjectNode();
        }

        if (!root.has("cantons") || !root.get("cantons").isObject()) {
            root.set("cantons", MAPPER.createObjectNode());
        }

        ObjectNode cantonsNode = (ObjectNode) root.get("cantons");

        int added = 0;

        for (Integer id : newCantonIds) {
            if (id == null || id <= 0) continue;
            String key = String.valueOf(id);

            if (cantonsNode.has(key)) continue;

            ObjectNode entry = MAPPER.createObjectNode();
            entry.set("resources", MAPPER.createObjectNode());
            entry.set("buildings", MAPPER.createObjectNode());
            cantonsNode.set(key, entry);
            added++;
        }

        MAPPER.writerWithDefaultPrettyPrinter().writeValue(distPath.toFile(), root);

        System.out.println("[CANTON][TOOL] merged cantons_distribution added=" + added
                + " file=" + distPath.toAbsolutePath());
    }

    // =================================================
    // cantons_states_info.json merge
    // =================================================
    private static final class StatesInfoFile {
        public Map<String, List<Integer>> states = new LinkedHashMap<>();
    }

    private static void mergeCantonsStatesInfo(Path outPath, String stateGroup, List<Integer> newCantonIds) throws Exception {

        Files.createDirectories(outPath.getParent());

        StatesInfoFile file;

        if (Files.exists(outPath)) {
            try {
                file = MAPPER.readValue(outPath.toFile(), StatesInfoFile.class);
                if (file == null) file = new StatesInfoFile();
                if (file.states == null) file.states = new LinkedHashMap<>();
            } catch (Exception e) {
                file = new StatesInfoFile();
            }
        } else {
            file = new StatesInfoFile();
        }

        String group = (stateGroup == null || stateGroup.isBlank()) ? "pending_state" : stateGroup.trim();

        List<Integer> list = file.states.computeIfAbsent(group, k -> new ArrayList<>());

        Set<Integer> set = new LinkedHashSet<>(list);
        for (Integer id : newCantonIds) {
            if (id == null || id <= 0) continue;
            set.add(id);
        }

        List<Integer> merged = new ArrayList<>(set);
        merged.sort(Integer::compareTo);
        file.states.put(group, merged);

        MAPPER.writerWithDefaultPrettyPrinter().writeValue(outPath.toFile(), file);

        System.out.println("[CANTON][TOOL] merged cantons_states_info group=" + group
                + " size=" + merged.size()
                + " file=" + outPath.toAbsolutePath());
    }

    // =================================================
    // Args
    // =================================================
    private static final class Args {
        final String defaultName;
        final String defaultType;
        final String stateGroup;

        private Args(String defaultName, String defaultType, String stateGroup) {
            this.defaultName = (defaultName == null) ? "UNKNOWN" : defaultName;
            this.defaultType = normalizeType(defaultType);
            this.stateGroup = (stateGroup == null || stateGroup.isBlank()) ? "pending_state" : stateGroup;
        }

        static Args parse(String[] args) {
            String name = "UNKNOWN";
            String type = "land";
            String state = "pending_state";

            if (args != null) {
                for (int i = 0; i < args.length; i++) {
                    String a = args[i];
                    if (a == null) continue;

                    if ("--name".equalsIgnoreCase(a) && i + 1 < args.length) {
                        name = args[++i];
                        continue;
                    }
                    if ("--type".equalsIgnoreCase(a) && i + 1 < args.length) {
                        type = args[++i];
                        continue;
                    }
                    if ("--state".equalsIgnoreCase(a) && i + 1 < args.length) {
                        state = args[++i];
                        continue;
                    }
                }
            }

            return new Args(name, type, state);
        }
    }

    private static String normalizeType(String t) {
        if (t == null) return "land";
        String s = t.trim().toLowerCase(Locale.ROOT);
        if (s.isEmpty()) return "land";
        if ("ocean".equals(s)) return "ocean";
        if ("lake".equals(s)) return "lake";
        return "land";
    }

    // =================================================
    // Helpers
    // =================================================
    private static int clampByte(int v) {
        return Math.max(0, Math.min(255, v));
    }

    private static Integer parseIntSafe(String s) {
        try {
            if (s == null) return null;
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private static String rgbToString(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        return r + "," + g + "," + b;
    }
}