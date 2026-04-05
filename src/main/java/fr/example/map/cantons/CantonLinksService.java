// file: src/main/java/fr/example/map/cantons/CantonLinksService.java
package fr.example.map.cantons;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.util.*;

/**
 * CantonLinksService — COS WM
 *
 * Stocke highway/railway/subway sous forme de "paths":
 * { "paths": [ [c1,c2,c3], [c10,c11], ... ] }
 *
 * ✅ addHighway/addRailway/addSubway :
 * - ajoute un segment (a,b) sous forme d'un path [a,b] (simple et sûr)
 * - évite les doublons (a,b) déjà présent (ordre indifférent)
 *
 * ✅ saveAll() écrit les 3 fichiers.
 */
public final class CantonLinksService {

    private static final String HIGHWAY_JSON = "resources_ldn/map/cantons/highway.json";
    private static final String RAILWAY_JSON = "resources_ldn/map/cantons/railway.json";
    private static final String SUBWAY_JSON  = "resources_ldn/map/cantons/subway.json";

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private static volatile boolean loaded = false;

    private static final List<List<Integer>> highways = new ArrayList<>();
    private static final List<List<Integer>> railways  = new ArrayList<>();
    private static final List<List<Integer>> subways   = new ArrayList<>();

    private CantonLinksService() {}

    // =================================================
    // LOAD / SAVE
    // =================================================
    public static void ensureLoaded() {
        if (loaded) return;
        loadAll();
    }

    public static void loadAll() {
        highways.clear();
        railways.clear();
        subways.clear();

        loadOne(HIGHWAY_JSON, highways, "HIGHWAY");
        loadOne(RAILWAY_JSON, railways, "RAILWAY");
        loadOne(SUBWAY_JSON,  subways,  "SUBWAY");

        loaded = true;
    }

    public static void saveAll() {
        ensureLoaded();
        saveOne(HIGHWAY_JSON, highways, "HIGHWAY");
        saveOne(RAILWAY_JSON, railways, "RAILWAY");
        saveOne(SUBWAY_JSON,  subways,  "SUBWAY");
    }

    // =================================================
    // GETTERS (si tu en as besoin ailleurs)
    // =================================================
    public static List<List<Integer>> getHighwayPathsSnapshot() {
        ensureLoaded();
        return deepCopy(highways);
    }

    public static List<List<Integer>> getRailwayPathsSnapshot() {
        ensureLoaded();
        return deepCopy(railways);
    }

    public static List<List<Integer>> getSubwayPathsSnapshot() {
        ensureLoaded();
        return deepCopy(subways);
    }

    // =================================================
    // ADD SEGMENTS
    // =================================================
    public static boolean addHighway(int a, int b) {
        return addSegment(highways, a, b);
    }

    public static boolean addRailway(int a, int b) {
        return addSegment(railways, a, b);
    }

    public static boolean addSubway(int a, int b) {
        return addSegment(subways, a, b);
    }

    private static boolean addSegment(List<List<Integer>> paths, int a, int b) {
        ensureLoaded();

        if (paths == null) return false;
        if (a <= 0 || b <= 0) return false;
        if (a == b) return false;

        // ✅ refuse doublon (a,b) ou (b,a) dans n'importe quel path
        if (containsSegment(paths, a, b)) return false;

        List<Integer> p = new ArrayList<>(2);
        p.add(a);
        p.add(b);
        paths.add(p);
        return true;
    }

    private static boolean containsSegment(List<List<Integer>> paths, int a, int b) {
        for (List<Integer> p : paths) {
            if (p == null || p.size() < 2) continue;

            for (int i = 0; i < p.size() - 1; i++) {
                Integer x = p.get(i);
                Integer y = p.get(i + 1);
                if (x == null || y == null) continue;

                int xa = x;
                int yb = y;

                if ((xa == a && yb == b) || (xa == b && yb == a)) {
                    return true;
                }
            }
        }
        return false;
    }

    // =================================================
    // IO helpers
    // =================================================
    private static void loadOne(String file, List<List<Integer>> out, String tag) {
        File f = new File(file);
        if (!f.exists()) {
            System.out.println("[CANTON][LINKS][" + tag + "] Missing: " + file);
            return;
        }

        try {
            LinksFile wrapper = MAPPER.readValue(f, LinksFile.class);
            if (wrapper == null || wrapper.paths == null) return;

            for (List<Integer> p : wrapper.paths) {
                if (p == null || p.size() < 2) continue;

                List<Integer> clean = new ArrayList<>();
                for (Integer v : p) {
                    if (v == null) continue;
                    int id = v;
                    if (id > 0) clean.add(id);
                }
                if (clean.size() >= 2) out.add(clean);
            }

            System.out.println("[CANTON][LINKS][" + tag + "] loaded paths=" + out.size());

        } catch (Exception e) {
            System.err.println("[CANTON][LINKS][" + tag + "] Failed load " + file + " err=" + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void saveOne(String file, List<List<Integer>> paths, String tag) {
        try {
            LinksFile wrapper = new LinksFile();
            wrapper.paths = (paths == null) ? new ArrayList<>() : deepCopy(paths);

            MAPPER.writerWithDefaultPrettyPrinter().writeValue(new File(file), wrapper);

            System.out.println("[CANTON][LINKS][" + tag + "] saved paths=" + wrapper.paths.size());

        } catch (Exception e) {
            System.err.println("[CANTON][LINKS][" + tag + "] Failed save " + file + " err=" + e.getMessage());
            e.printStackTrace();
        }
    }

    private static List<List<Integer>> deepCopy(List<List<Integer>> src) {
        if (src == null || src.isEmpty()) return Collections.emptyList();
        List<List<Integer>> out = new ArrayList<>(src.size());
        for (List<Integer> p : src) {
            if (p == null) continue;
            out.add(new ArrayList<>(p));
        }
        return out;
    }

    // =================================================
    // DTO
    // =================================================
    private static final class LinksFile {
        public List<List<Integer>> paths = new ArrayList<>();
    }
}
