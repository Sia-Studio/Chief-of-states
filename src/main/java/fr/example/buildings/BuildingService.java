// file: src/main/java/fr/example/buildings/BuildingService.java
package fr.example.buildings;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

/**
 * BuildingService — COS WM
 *
 * Charge les defs depuis resources_ldn/buildings/*.json
 * Format attendu:
 * { "buildings": [ { ...BuildingDef... }, ... ] }
 *
 * ✅ Cache:
 * - loadAll() idempotent
 * - get/getAll ne reload pas en boucle
 */
public final class BuildingService {

    private static final Path ROOT = Paths.get("resources_ldn", "buildings");

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private static final Map<String, BuildingDef> BY_ID = new LinkedHashMap<>();
    private static volatile boolean loaded = false;
    private static volatile int loadedFiles = 0;

    private BuildingService() {}

    // =================================================
    // API CORE
    // =================================================
    public static boolean isLoaded() { return loaded; }

    public static void loadAll() {
        if (loaded) return;

        BY_ID.clear();
        loadedFiles = 0;

        if (!Files.exists(ROOT) || !Files.isDirectory(ROOT)) {
            System.err.println("[BUILDINGS] Missing folder: " + ROOT.toAbsolutePath());
            loaded = true;
            return;
        }

        try {
            Files.list(ROOT)
                    .filter(p -> p != null && p.toString().toLowerCase(Locale.ROOT).endsWith(".json"))
                    .sorted()
                    .forEach(BuildingService::loadOneFileSafe);

            loaded = true;
            System.out.println("[BUILDINGS] Loaded defs=" + BY_ID.size() + " from files=" + loadedFiles);

        } catch (Exception e) {
            System.err.println("[BUILDINGS] Failed list folder: " + e.getMessage());
            e.printStackTrace();
            loaded = true;
        }
    }

    private static void loadOneFileSafe(Path p) {
        if (p == null) return;

        try {
            File f = p.toFile();
            if (!f.exists()) return;

            BuildingFile wrapper = MAPPER.readValue(f, BuildingFile.class);
            loadedFiles++;

            if (wrapper == null || wrapper.buildings == null || wrapper.buildings.isEmpty()) return;

            for (BuildingDef def : wrapper.buildings) {
                if (def == null) continue;
                String id = safe(def.getId());
                if (id.isBlank()) continue;

                // normalisation min
                def.setId(id);
                if (safe(def.getName()).isBlank()) def.setName(id);

                // 🔒 maps safe (évite NPE GUI/production)
                if (def.getResourceInput() == null) def.setResourceInput(Collections.emptyMap());
                if (def.getResourceOutput() == null) def.setResourceOutput(Collections.emptyMap());
                if (def.getJobs() == null) def.setJobs(Collections.emptyMap());

                BY_ID.put(id.toLowerCase(Locale.ROOT), def);
            }

        } catch (Exception e) {
            System.err.println("[BUILDINGS] Failed load file: " + p + " err=" + e.getMessage());
            e.printStackTrace();
        }
    }

    /** Alias utilisé partout. */
    public static BuildingDef get(String id) {
        ensureLoaded();
        String k = safe(id).toLowerCase(Locale.ROOT);
        if (k.isBlank()) return null;
        return BY_ID.get(k);
    }

    /** Compat (souvent utilisé dans GUI). */
    public static BuildingDef getDef(String id) { return get(id); }

    public static Collection<BuildingDef> getAll() {
        ensureLoaded();
        return Collections.unmodifiableCollection(BY_ID.values());
    }

    public static int count() {
        ensureLoaded();
        return BY_ID.size();
    }

    /** Debug/dev: force reload. */
    public static void reloadAll() {
        loaded = false;
        loadAll();
    }

    // =================================================
    // ✅ COMPAT: méthodes anciennes attendues
    // =================================================

    /**
     * ✅ IMPORTANT: certains appels attendent une List (pas une Collection).
     * => getAllDefs() renvoie une LIST (compat legacy).
     */
    public static List<BuildingDef> getAllDefs() {
        ensureLoaded();
        return new ArrayList<>(BY_ID.values());
    }

    /** Alias compat (si du code appelait explicitement "...List"). */
    public static List<BuildingDef> getAllDefsList() {
        return getAllDefs();
    }

    /** Si tu veux une vue non-modifiable en Collection (optionnel). */
    public static Collection<BuildingDef> getAllDefsView() {
        return getAll();
    }

    /** Compat UI : retourne le nom affiché d'un building, fallback = id. */
    public static String getDisplayName(String id) {
        BuildingDef def = get(id);
        if (def == null) return safe(id);
        String n = safe(def.getName());
        return n.isBlank() ? safe(def.getId()) : n;
    }

    /** Compat UI : retourne l'icone d'un building (texture path), ou null. */
    public static String getIcon(String id) {
        BuildingDef def = get(id);
        if (def == null) return null;
        String ico = safe(def.getIcon());
        return ico.isBlank() ? null : ico;
    }

    /**
     * Compat UI : formate une map buildingId -> count en texte lisible.
     * Exemple: "Farms x2, Factory x1"
     */
    public static String getBuildingsAsText(Map<String, ? extends Number> buildings) {
        if (buildings == null || buildings.isEmpty()) return "";

        List<Map.Entry<String, ? extends Number>> entries = new ArrayList<>(buildings.entrySet());
        entries.removeIf(e -> e == null || e.getKey() == null || e.getKey().isBlank());

        entries.sort((a, b) -> {
            String da = getDisplayName(a.getKey());
            String db = getDisplayName(b.getKey());
            return da.compareToIgnoreCase(db);
        });

        List<String> parts = new ArrayList<>();
        for (var e : entries) {
            String id = safe(e.getKey());
            long v = (e.getValue() == null) ? 0L : e.getValue().longValue();
            if (v <= 0) continue;
            parts.add(getDisplayName(id) + " x" + v);
        }

        return String.join(", ", parts);
    }

    /** Variante pratique multi-lignes (tooltips/overlays). */
    public static String getBuildingsAsMultilineText(Map<String, ? extends Number> buildings) {
        String s = getBuildingsAsText(buildings);
        return s.isBlank() ? "" : s.replace(", ", "\n");
    }

    /**
     * Compat UI : formate une map "manquants" (buildingId -> missingCount) en texte.
     * Exemple: "Farms x1, Factory x3"
     */
    public static String getMissingAsText(Map<String, ? extends Number> missing) {
        if (missing == null || missing.isEmpty()) return "";

        List<Map.Entry<String, ? extends Number>> entries = new ArrayList<>(missing.entrySet());
        entries.removeIf(e -> e == null || e.getKey() == null || e.getKey().isBlank());

        entries.sort((a, b) -> {
            String da = getDisplayName(a.getKey());
            String db = getDisplayName(b.getKey());
            return da.compareToIgnoreCase(db);
        });

        List<String> parts = new ArrayList<>();
        for (var e : entries) {
            String id = safe(e.getKey());
            long v = (e.getValue() == null) ? 0L : e.getValue().longValue();
            if (v <= 0) continue;
            parts.add(getDisplayName(id) + " x" + v);
        }

        return String.join(", ", parts);
    }

    // =================================================
    // INTERNAL
    // =================================================
    private static void ensureLoaded() {
        if (!loaded) loadAll();
    }

    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }

    // =================================================
    // DTO wrapper
    // =================================================
    private static final class BuildingFile {
        public List<BuildingDef> buildings = new ArrayList<>();
    }
}
