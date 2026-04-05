package fr.example.jobs;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.nio.file.*;
import java.util.*;

public final class JobRegistry {

    private static final Path ROOT = Paths.get("resources_ldn", "jobs");
    private static final ObjectMapper JSON = new ObjectMapper();

    private static final Map<String, JobDefinition> JOBS = new LinkedHashMap<>();
    private static boolean loaded = false;

    private JobRegistry() {}

    public static void loadAll() {
        JOBS.clear();

        if (!Files.exists(ROOT)) {
            System.out.println("[JOBS] Missing folder: " + ROOT.toAbsolutePath());
            loaded = true;
            return;
        }

        int files = 0;
        int defs = 0;

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(ROOT, "*.json")) {
            for (Path p : stream) {
                files++;
                defs += loadFile(p);
            }
        } catch (Exception e) {
            System.out.println("[JOBS] Load error: " + e.getMessage());
        }

        loaded = true;
        System.out.println("[JOBS] Loaded defs=" + JOBS.size() + " (parsed=" + defs + ") from files=" + files);
    }

    public static boolean isLoaded() { return loaded; }

    public static JobDefinition get(String id) {
        ensureLoaded();
        if (id == null) return null;
        return JOBS.get(id.trim());
    }

    public static Collection<JobDefinition> all() {
        ensureLoaded();
        return Collections.unmodifiableCollection(JOBS.values());
    }

    // -------------------------

    private static void ensureLoaded() {
        if (!loaded) loadAll();
    }

    private static int loadFile(Path p) {
        try {
            JsonNode root = JSON.readTree(p.toFile());
            if (root == null) return 0;

            int added = 0;

            // Format A: { "jobs": [ {id,...}, ... ] }
            JsonNode arr = root.get("jobs");
            if (arr != null && arr.isArray()) {
                for (JsonNode n : arr) {
                    if (n == null || !n.isObject()) continue;

                    String id = text(n, "id");
                    if (id == null || id.isBlank()) continue;

                    JobDefinition def = new JobDefinition();
                    def.setId(id.trim());
                    def.setPercentage_salary(intVal(n, "percentage_salary", 0));
                    def.setSocial_class(text(n, "social_class"));

                    JOBS.put(def.getId(), def);
                    added++;
                }
                return added;
            }

            // Format B: { "worker": { ... }, "cadre": { ... } }
            if (root.isObject()) {
                Iterator<Map.Entry<String, JsonNode>> it = root.fields();
                while (it.hasNext()) {
                    Map.Entry<String, JsonNode> e = it.next();
                    String id = e.getKey();
                    JsonNode n = e.getValue();
                    if (id == null || id.isBlank()) continue;
                    if (n == null || !n.isObject()) continue;

                    JobDefinition def = new JobDefinition();
                    def.setId(id.trim());
                    def.setPercentage_salary(intVal(n, "percentage_salary", 0));
                    def.setSocial_class(text(n, "social_class"));

                    JOBS.put(def.getId(), def);
                    added++;
                }
            }

            return added;

        } catch (Exception e) {
            System.out.println("[JOBS] Failed file=" + p.getFileName() + " err=" + e.getMessage());
            return 0;
        }
    }

    private static String text(JsonNode n, String k) {
        JsonNode v = n.get(k);
        if (v == null || v.isNull()) return null;
        String s = v.asText(null);
        return (s == null) ? null : s.trim();
    }

    private static int intVal(JsonNode n, String k, int def) {
        JsonNode v = n.get(k);
        if (v == null || v.isNull()) return def;
        if (v.isNumber()) return v.asInt(def);
        try { return Integer.parseInt(v.asText().trim()); }
        catch (Exception ignored) { return def; }
    }
}
