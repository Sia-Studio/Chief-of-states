// file: src/main/java/fr/example/buildings/construction/ConstructionQueueService.java
package fr.example.buildings.construction;

import fr.example.buildings.BuildingDef;
import fr.example.buildings.BuildingService;
import fr.example.game.country.CountryRuntime;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stock des chantiers en cours (bleu).
 *
 * ✅ FIX COS WM:
 * - plus de WeakHashMap<CountryRuntime,...> (instabilité si CountryRuntime est recréé)
 * - stockage par countryId (String) => stable
 */
public final class ConstructionQueueService {

    private ConstructionQueueService() {}

    /** countryId -> (cantonKey -> order) */
    private static final ConcurrentHashMap<String, ConcurrentHashMap<String, ConstructionOrder>> QUEUES =
            new ConcurrentHashMap<>();

    private static ConcurrentHashMap<String, ConstructionOrder> getQueueMutable(CountryRuntime country) {
        String cid = safeCountryId(country);
        if (cid == null) return new ConcurrentHashMap<>();
        return QUEUES.computeIfAbsent(cid, k -> new ConcurrentHashMap<>());
    }

    /** Snapshot safe. */
    public static Map<String, ConstructionOrder> getQueue(CountryRuntime country) {
        if (country == null) return Collections.emptyMap();
        ConcurrentHashMap<String, ConstructionOrder> q = getQueueMutable(country);
        if (q.isEmpty()) return Collections.emptyMap();
        return Collections.unmodifiableMap(new LinkedHashMap<>(q));
    }

    public static boolean hasOngoing(CountryRuntime country, String cantonId) {
        if (country == null) return false;
        String key = normalizeKey(cantonId);
        if (key == null) return false;

        ConstructionOrder o = getQueueMutable(country).get(key);
        return o != null && o.status == ConstructionStatus.ONGOING;
    }

    public static Collection<ConstructionOrder> getAll(CountryRuntime country) {
        if (country == null) return Collections.emptyList();
        ConcurrentHashMap<String, ConstructionOrder> q = getQueueMutable(country);
        if (q.isEmpty()) return Collections.emptyList();
        return List.copyOf(q.values());
    }

    /** CAS loop start (comme ton fix précédent) */
    public static boolean start(CountryRuntime country, String cantonId, String buildingId) {
        if (country == null) return false;

        String key = normalizeKey(cantonId);
        String bid = normalizeKey(buildingId);

        if (key == null || bid == null) {
            System.out.println("[BUILD][QUEUE] start refused (null key/bid) canton=" + cantonId + " building=" + buildingId);
            return false;
        }

        if (!BuildingService.isLoaded()) BuildingService.loadAll();

        BuildingDef def = BuildingService.get(bid);
        if (def == null) {
            System.err.println("[BUILD][QUEUE] start refused UNKNOWN buildingId=" + bid
                    + " defs=" + BuildingService.count());
            return false;
        }

        int days = Math.max(1, def.getTimeToBuildDays());
        ConstructionOrder order = new ConstructionOrder(key, bid, days);

        ConcurrentHashMap<String, ConstructionOrder> q = getQueueMutable(country);

        for (int attempt = 0; attempt < 8; attempt++) {

            ConstructionOrder cur = q.get(key);

            if (cur == null) {
                ConstructionOrder prev = q.putIfAbsent(key, order);
                if (prev == null) {
                    System.out.println("[BUILD][QUEUE] start canton=" + key + " building=" + bid + " days=" + days);
                    return true;
                }
                continue;
            }

            if (cur.status == ConstructionStatus.ONGOING) {
                System.out.println("[BUILD][QUEUE] already ongoing canton=" + key);
                return false;
            }

            if (q.replace(key, cur, order)) {
                System.out.println("[BUILD][QUEUE] start(replace) canton=" + key + " building=" + bid + " days=" + days);
                return true;
            }
        }

        System.out.println("[BUILD][QUEUE] start race (too many retries) canton=" + key + " building=" + bid);
        return false;
    }

    public static void tickDays(CountryRuntime country, int days) {
        if (country == null) return;
        if (days <= 0) return;

        ConcurrentHashMap<String, ConstructionOrder> q = getQueueMutable(country);

        System.out.println("[BUILD][QUEUE] tickDays country=" + safeCountryId(country)
                + " days=" + days + " qSize=" + q.size());

        if (q.isEmpty()) return;

        for (ConstructionOrder o : q.values()) {
            if (o == null) continue;
            if (o.status != ConstructionStatus.ONGOING) continue;

            o.remainingDays -= days;
            if (o.remainingDays <= 0) {
                o.remainingDays = 0;
                o.status = ConstructionStatus.DONE;
            }
        }
    }

    public static List<ConstructionOrder> consumeDone(CountryRuntime country) {
        if (country == null) return Collections.emptyList();

        ConcurrentHashMap<String, ConstructionOrder> q = getQueueMutable(country);
        if (q.isEmpty()) return Collections.emptyList();

        List<ConstructionOrder> done = new ArrayList<>();

        for (Map.Entry<String, ConstructionOrder> e : q.entrySet()) {
            ConstructionOrder o = e.getValue();
            if (o == null) continue;

            if (o.status == ConstructionStatus.DONE) {
                if (q.remove(e.getKey(), o)) {
                    done.add(o);
                }
            }
        }

        return done.isEmpty() ? Collections.emptyList() : done;
    }

    public static void clearAll(CountryRuntime country) {
        if (country == null) return;
        ConcurrentHashMap<String, ConstructionOrder> q = getQueueMutable(country);
        q.clear();
    }

    // =================================================
    // DTO
    // =================================================
    public enum ConstructionStatus {
        ONGOING,
        DONE
    }

    public static final class ConstructionOrder {
        public final String cantonId;
        public final String buildingId;
        public final int totalDays;

        public volatile int remainingDays;
        public volatile ConstructionStatus status = ConstructionStatus.ONGOING;

        public ConstructionOrder(String cantonId, String buildingId, int totalDays) {
            this.cantonId = cantonId;
            this.buildingId = buildingId;
            this.totalDays = Math.max(1, totalDays);
            this.remainingDays = this.totalDays;
        }
    }

    // =================================================
    // HELPERS
    // =================================================
    private static String normalizeKey(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private static String safeCountryId(CountryRuntime c) {
        if (c == null) return null;
        try { return normalizeKey(c.getId()); } catch (Throwable ignored) {}
        return null;
    }
}
