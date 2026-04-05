// file: src/main/java/fr/example/map/cantons/CantonDistributionService.java
package fr.example.map.cantons;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.example.map.State;

import java.io.File;
import java.util.*;

/**
 * Service global (simple) pour :
 * - charger cantons_distribution.json
 * - obtenir resources/buildings par canton
 * - agréger pour un State (somme des cantons)
 *
 * Objectif : migration sans casser l'API State.getResource/getBuilding.
 *
 * ✅ PATCH STARTUP PARALLEL SAFE :
 * - build local puis publication atomique
 * - snapshots lecture-safe
 * - loadAll synchronisé
 */
public final class CantonDistributionService {

    private static final String FILE =
            "resources_ldn/map/cantons/cantons_distribution.json";

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    /** cantonId -> entry */
    private static volatile Map<Integer, CantonDistributionEntry> DATA =
            Collections.emptyMap();

    private static volatile boolean loaded = false;

    private static final Object LOAD_LOCK = new Object();

    private CantonDistributionService() {}

    // =================================================
    // LOAD
    // =================================================
    public static void loadAll() {
        synchronized (LOAD_LOCK) {

            File f = new File(FILE);
            if (!f.exists()) {
                System.err.println("[CANTONS][DIST] Missing file: " + FILE);
                DATA = Collections.emptyMap();
                loaded = true;
                return;
            }

            Map<Integer, CantonDistributionEntry> localData = new HashMap<>();

            try {
                CantonDistributionFile wrapper =
                        MAPPER.readValue(f, CantonDistributionFile.class);

                if (wrapper == null || wrapper.getCantons() == null || wrapper.getCantons().isEmpty()) {
                    DATA = Collections.emptyMap();
                    loaded = true;
                    System.out.println("[CANTONS][DIST] Loaded 0 cantons (empty file)");
                    return;
                }

                for (var e : wrapper.getCantons().entrySet()) {
                    String key = e.getKey();
                    CantonDistributionEntry entry = e.getValue();
                    if (key == null || key.isBlank() || entry == null) continue;

                    try {
                        int id = Integer.parseInt(key.trim());
                        localData.put(id, entry);
                    } catch (NumberFormatException nfe) {
                        System.err.println("[CANTONS][DIST] Skip invalid canton key: " + key);
                    }
                }

                DATA = localData;
                loaded = true;

                System.out.println("[CANTONS][DIST] Loaded cantons=" + DATA.size());

            } catch (Exception ex) {
                System.err.println("[CANTONS][DIST] Failed to load " + FILE);
                ex.printStackTrace();
                DATA = Collections.emptyMap();
                loaded = true;
            }
        }
    }

    private static void ensureLoaded() {
        if (!loaded) loadAll();
    }

    public static boolean isLoaded() {
        return loaded;
    }

    public static Set<Integer> getAllCantonIds() {
        ensureLoaded();
        Map<Integer, CantonDistributionEntry> snapshot = DATA;
        if (snapshot.isEmpty()) return Collections.emptySet();
        return Collections.unmodifiableSet(new HashSet<>(snapshot.keySet()));
    }

    // =================================================
    // ACCESS CANTON
    // =================================================
    public static CantonDistributionEntry getEntry(int cantonId) {
        ensureLoaded();
        return DATA.get(cantonId);
    }

    public static Map<String, Long> getBuildingsSnapshot(int cantonId) {
        ensureLoaded();
        CantonDistributionEntry e = DATA.get(cantonId);
        if (e == null) return Collections.emptyMap();
        Map<String, Long> b = e.getBuildings();
        if (b == null || b.isEmpty()) return Collections.emptyMap();
        return Collections.unmodifiableMap(new HashMap<>(b));
    }

    public static Map<String, Long> getResourcesSnapshot(int cantonId) {
        ensureLoaded();
        CantonDistributionEntry e = DATA.get(cantonId);
        if (e == null) return Collections.emptyMap();
        Map<String, Long> r = e.getResources();
        if (r == null || r.isEmpty()) return Collections.emptyMap();
        return Collections.unmodifiableMap(new HashMap<>(r));
    }

    public static long getCantonResource(int cantonId, String resourceId) {
        ensureLoaded();
        if (resourceId == null || resourceId.isBlank()) return 0L;

        CantonDistributionEntry e = DATA.get(cantonId);
        if (e == null) return 0L;

        Map<String, Long> res = e.getResources();
        if (res == null || res.isEmpty()) return 0L;

        Long v = res.get(resourceId);
        return v == null ? 0L : Math.max(0L, v);
    }

    public static long getCantonBuilding(int cantonId, String buildingId) {
        ensureLoaded();
        if (buildingId == null || buildingId.isBlank()) return 0L;

        CantonDistributionEntry e = DATA.get(cantonId);
        if (e == null) return 0L;

        Map<String, Long> b = e.getBuildings();
        if (b == null || b.isEmpty()) return 0L;

        Long v = b.get(buildingId);
        return v == null ? 0L : Math.max(0L, v);
    }

    public static Map<String, Long> getCantonResources(int cantonId) {
        ensureLoaded();
        CantonDistributionEntry e = DATA.get(cantonId);
        if (e == null) return Collections.emptyMap();
        Map<String, Long> r = e.getResources();
        if (r == null || r.isEmpty()) return Collections.emptyMap();
        return r;
    }

    public static Map<String, Long> getCantonBuildings(int cantonId) {
        ensureLoaded();
        CantonDistributionEntry e = DATA.get(cantonId);
        if (e == null) return Collections.emptyMap();
        Map<String, Long> b = e.getBuildings();
        if (b == null || b.isEmpty()) return Collections.emptyMap();
        return b;
    }

    public static int getTotalBuildingsInCanton(int cantonId) {
        ensureLoaded();
        CantonDistributionEntry e = DATA.get(cantonId);
        if (e == null) return 0;

        Map<String, Long> b = e.getBuildings();
        if (b == null || b.isEmpty()) return 0;

        long sum = 0;
        for (Long v : b.values()) {
            if (v == null) continue;
            sum += Math.max(0L, v);
        }
        if (sum <= 0) return 0;
        if (sum > Integer.MAX_VALUE) return Integer.MAX_VALUE;
        return (int) sum;
    }

    // =================================================
    // AGGREGATION STATE (somme cantons)
    // =================================================
    public static Map<String, Long> aggregateResourcesForState(State state) {
        ensureLoaded();
        if (state == null || state.isOcean()) return Collections.emptyMap();

        Map<Integer, CantonDistributionEntry> snapshot = DATA;
        Map<String, Long> out = new HashMap<>();

        for (Integer cid : state.getCantons()) {
            if (cid == null) continue;

            CantonDistributionEntry e = snapshot.get(cid);
            if (e == null) continue;

            Map<String, Long> res = e.getResources();
            if (res == null || res.isEmpty()) continue;

            for (var it : res.entrySet()) {
                String k = it.getKey();
                long v = it.getValue() == null ? 0L : Math.max(0L, it.getValue());
                if (k == null || k.isBlank() || v <= 0) continue;

                out.put(k, out.getOrDefault(k, 0L) + v);
            }
        }

        return out;
    }

    // =================================================
    // RUNTIME WRITE API (in-memory)
    // =================================================

    public static void addBuildingRuntime(int cantonId, String buildingId, long delta) {
        if (cantonId <= 0) return;
        if (buildingId == null || buildingId.isBlank()) return;
        if (delta == 0) return;

        ensureLoadedOrTryLoad();

        synchronized (LOAD_LOCK) {
            Map<Integer, CantonDistributionEntry> mutable = new HashMap<>(DATA);

            CantonDistributionEntry e = mutable.get(cantonId);
            if (e == null) {
                e = new CantonDistributionEntry();
                e.setCantonId(cantonId);
                mutable.put(cantonId, e);
            }

            Map<String, Long> b = e.getBuildingsMutable();
            if (b == null) {
                b = new HashMap<>();
                e.setBuildings(b);
            }

            String bid = buildingId.trim();
            long cur = Math.max(0L, b.getOrDefault(bid, 0L));
            long next = cur + delta;
            if (next <= 0L) b.remove(bid);
            else b.put(bid, next);

            DATA = mutable;
        }
    }

    public static void setBuildingRuntime(int cantonId, String buildingId, long value) {
        if (cantonId <= 0) return;
        if (buildingId == null || buildingId.isBlank()) return;

        ensureLoadedOrTryLoad();

        synchronized (LOAD_LOCK) {
            Map<Integer, CantonDistributionEntry> mutable = new HashMap<>(DATA);

            CantonDistributionEntry e = mutable.get(cantonId);
            if (e == null) {
                e = new CantonDistributionEntry();
                e.setCantonId(cantonId);
                mutable.put(cantonId, e);
            }

            Map<String, Long> b = e.getBuildingsMutable();
            if (b == null) {
                b = new HashMap<>();
                e.setBuildings(b);
            }

            String bid = buildingId.trim();
            long v = Math.max(0L, value);
            if (v == 0L) b.remove(bid);
            else b.put(bid, v);

            DATA = mutable;
        }
    }

    // =================================================
    // INTERNAL
    // =================================================

    private static void ensureLoadedOrTryLoad() {
        try {
            if (!isLoaded()) loadAll();
        } catch (Throwable ignored) {
        }
    }

    public static Map<String, Long> aggregateBuildingsForState(State state) {
        ensureLoaded();
        if (state == null || state.isOcean()) return Collections.emptyMap();

        Map<Integer, CantonDistributionEntry> snapshot = DATA;
        Map<String, Long> out = new HashMap<>();

        for (Integer cid : state.getCantons()) {
            if (cid == null) continue;

            CantonDistributionEntry e = snapshot.get(cid);
            if (e == null) continue;

            Map<String, Long> b = e.getBuildings();
            if (b == null || b.isEmpty()) continue;

            for (var it : b.entrySet()) {
                String k = it.getKey();
                long v = it.getValue() == null ? 0L : Math.max(0L, it.getValue());
                if (k == null || k.isBlank() || v <= 0) continue;

                out.put(k, out.getOrDefault(k, 0L) + v);
            }
        }

        return out;
    }

    public static long aggregateResourceForState(State state, String resourceId) {
        if (resourceId == null || resourceId.isBlank()) return 0L;
        Map<String, Long> m = aggregateResourcesForState(state);
        return Math.max(0L, m.getOrDefault(resourceId, 0L));
    }

    public static long aggregateBuildingForState(State state, String buildingId) {
        if (buildingId == null || buildingId.isBlank()) return 0L;
        Map<String, Long> m = aggregateBuildingsForState(state);
        return Math.max(0L, m.getOrDefault(buildingId, 0L));
    }
}