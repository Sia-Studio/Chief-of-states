// file: src/main/java/fr/example/laws/national/NationalLawRegistry.java
package fr.example.laws.national;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public final class NationalLawRegistry {

    // ✅ chemin demandé
    private static final Path ROOT =
            Paths.get("resources_ldn", "laws", "national");

    private static final Map<String, NationalLawData> byId =
            new LinkedHashMap<>();

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private NationalLawRegistry() {}

    public static void loadAll() {
        byId.clear();

        if (!Files.exists(ROOT)) {
            System.err.println("[NATIONAL_LAWS] Folder missing: " + ROOT.toAbsolutePath());
            return;
        }

        int files = 0;
        int laws = 0;

        try (DirectoryStream<Path> ds = Files.newDirectoryStream(ROOT, "*.json")) {
            for (Path p : ds) {
                files++;
                laws += loadFile(p);
            }
        } catch (IOException e) {
            System.err.println("[NATIONAL_LAWS] Failed to scan folder: " + ROOT.toAbsolutePath());
            e.printStackTrace();
        }

        System.out.println("[NATIONAL_LAWS] Loaded laws=" + laws + " files=" + files);
        System.out.println("[NATIONAL_LAWS] ids=" + byId.keySet());
    }

    private static int loadFile(Path p) {

        try {
            String raw = Files.readString(p);
            JsonNode root = MAPPER.readTree(raw);

            List<JsonNode> nodes = extractLawNodes(root);

            int count = 0;
            for (JsonNode n : nodes) {
                NationalLawData d = parseOne(n, p.getFileName().toString());
                if (d == null) continue;

                String id = d.getId();
                if (byId.containsKey(id)) {
                    System.err.println("[NATIONAL_LAWS] Duplicate id=" + id + " (file=" + p.getFileName() + "), overwriting");
                }
                byId.put(id, d);
                count++;
            }

            System.out.println("[NATIONAL_LAWS] file=" + p.getFileName() + " laws=" + count);
            return count;

        } catch (Exception e) {
            System.err.println("[NATIONAL_LAWS] Failed to load: " + p.getFileName());
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * Accepte:
     * - single object: { "id":"...", "icon":"...", "modifiers":[...] }
     * - [ {...}, {...} ]
     * - { "national_laws": [ ... ] }
     * - { "id1": {...}, "id2": {...} }  (map)
     */
    private static List<JsonNode> extractLawNodes(JsonNode root) {

        List<JsonNode> out = new ArrayList<>();
        if (root == null || root.isNull()) return out;

        // A) array
        if (root.isArray()) {
            for (JsonNode n : root) out.add(n);
            return out;
        }

        // B) object
        if (root.isObject()) {

            // ✅ NEW: single law object (ton cas)
            JsonNode id = root.get("id");
            if (id != null && id.isTextual() && !id.asText().isBlank()) {
                out.add(root);
                return out;
            }

            // wrapper
            JsonNode arr = root.get("national_laws");
            if (arr != null && arr.isArray()) {
                for (JsonNode n : arr) out.add(n);
                return out;
            }

            // map id -> object
            Iterator<Map.Entry<String, JsonNode>> it = root.fields();
            while (it.hasNext()) {
                Map.Entry<String, JsonNode> e = it.next();
                String key = e.getKey();
                JsonNode val = e.getValue();
                if (val != null && val.isObject()) {
                    // injecte id si manquant
                    if (val.get("id") == null || val.get("id").isNull()) {
                        ((ObjectNode) val).put("id", key);
                    }
                    out.add(val);
                }
            }
        }

        return out;
    }

    private static NationalLawData parseOne(JsonNode node, String filename) {
        if (node == null || !node.isObject()) return null;

        String id = text(node, "id");
        if (id == null || id.isBlank()) {
            System.err.println("[NATIONAL_LAWS] Missing id in file=" + filename);
            return null;
        }

        String icon = text(node, "icon");
        if (icon == null) icon = "";

        List<NationalLawModifier> mods = new ArrayList<>();
        JsonNode m = node.get("modifiers");
        if (m != null && m.isArray()) {
            for (JsonNode one : m) {
                if (one == null || !one.isObject()) continue;

                String key = text(one, "key");
                if (key == null || key.isBlank()) continue;

                float value = (float) doubleOr(one.get("value"), 0.0);
                int days = (int) longOr(one.get("days"), 0);

                NationalLawModifier nm = new NationalLawModifier();
                nm.setKey(key);
                nm.setValue(value);
                nm.setDays(days);
                mods.add(nm);
            }
        }

        NationalLawData d = new NationalLawData();
        d.setId(id.trim());
        d.setIcon(icon.trim());
        d.setModifiers(mods);
        return d;
    }

    private static String text(JsonNode n, String field) {
        JsonNode v = (n == null) ? null : n.get(field);
        if (v == null || v.isNull()) return null;
        if (v.isTextual()) return v.asText();
        return String.valueOf(v.asText());
    }

    private static double doubleOr(JsonNode n, double def) {
        if (n == null || n.isNull()) return def;
        if (n.isNumber()) return n.asDouble(def);
        try { return Double.parseDouble(n.asText()); } catch (Exception ignored) { return def; }
    }

    private static long longOr(JsonNode n, long def) {
        if (n == null || n.isNull()) return def;
        if (n.isNumber()) return n.asLong(def);
        try { return Long.parseLong(n.asText()); } catch (Exception ignored) { return def; }
    }

    // =========================
    // ACCESS
    // =========================
    public static NationalLawData get(String id) {
        return byId.get(id);
    }

    public static Collection<NationalLawData> all() {
        return Collections.unmodifiableCollection(byId.values());
    }
}