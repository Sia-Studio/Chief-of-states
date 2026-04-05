// file: src/main/java/fr/example/buildings/construction/ConstructionMode.java
package fr.example.buildings.construction;

import fr.example.map.MapRenderInvalidation;
import fr.example.map.cantons.CantonDistributionService;
import fr.example.map.cantons.CantonLinksService;

import java.util.*;

/**
 * ConstructionMode — COS WM
 *
 * ✅ PERF:
 * - FULL rebuild overlay uniquement via overlayDirty (enter/exit/selectBuilding/refresh)
 * - clic +1/-1 => update partiel (MapPanel.paint + uploadRect) => NE DOIT PAS set overlayDirty
 *
 * ✅ Link-buildings:
 * - clic canton A puis canton B => crée un lien persisté + invalidate links overlay
 */
public final class ConstructionMode {

    private ConstructionMode() {}

    // =================================================
    // STATE
    // =================================================
    private static volatile boolean active = false;

    /** Dirty flag pour FULL rebuild overlay (MapPanel). */
    private static volatile boolean overlayDirty = true;

    /** Bâtiment sélectionné */
    private static volatile String selectedBuildingId = null;

    /** cantonId -> (buildingId -> count) */
    private static final Map<Integer, Map<String, Integer>> queue = new HashMap<>();

    /** cap construction par canton */
    private static final int MAX_BUILDINGS_PER_CANTON = 5;

    // =================================================
    // LINK MODE (A puis B)
    // =================================================
    private static volatile Integer pendingLinkStartCanton = null;

    public static boolean isLinkSelected() {
        return isLinkId(selectedBuildingId);
    }

    public static Integer getPendingLinkStartCanton() {
        return pendingLinkStartCanton;
    }

    private static void resetLinkSelection() {
        pendingLinkStartCanton = null;
    }

    public static boolean onLinkClick(int cantonId) {
        if (!active) return false;
        if (!isLinkSelected()) return false;
        if (cantonId <= 0) return false;

        Integer a = pendingLinkStartCanton;

        if (a == null) {
            pendingLinkStartCanton = cantonId;
            return false;
        }

        pendingLinkStartCanton = null;
        if (a == cantonId) return false;

        boolean added;
        String id = selectedBuildingId;

        if ("highway".equalsIgnoreCase(id)) {
            added = CantonLinksService.addHighway(a, cantonId);
        } else if ("railway".equalsIgnoreCase(id)) {
            added = CantonLinksService.addRailway(a, cantonId);
        } else {
            added = CantonLinksService.addSubway(a, cantonId);
        }

        if (!added) return false;

        CantonLinksService.saveAll();
        MapRenderInvalidation.invalidateLinks(); // ✅ rebuild links overlay (MapPanel)
        return true;
    }

    // =================================================
    // PREVIEW (dernier ajout/retrait)
    // =================================================
    private static volatile int lastCantonId = -1;
    private static volatile String lastBuildingId = null;
    private static volatile int lastDelta = 0;
    private static volatile int lastTotal = 0;

    public static int getLastCantonId() { return lastCantonId; }
    public static String getLastBuildingId() { return lastBuildingId; }
    public static int getLastDelta() { return lastDelta; }
    public static int getLastTotal() { return lastTotal; }

    private static void setPreview(int cantonId, String buildingId, int delta, int total) {
        lastCantonId = cantonId;
        lastBuildingId = buildingId;
        lastDelta = delta;
        lastTotal = total;
    }

    // =================================================
    // MODE
    // =================================================
    public static boolean isActive() { return active; }

    public static void setActive(boolean v) {
        if (active != v) {
            active = v;
            markOverlayDirty(); // ✅ FULL rebuild uniquement enter/exit
        }
        if (!active) resetLinkSelection();
    }

    public static void toggle() { setActive(!active); }

    public static void enter() { setActive(true); }
    public static void exit()  { setActive(false); }

    /** Force FULL rebuild overlay (enter/exit/selectBuilding/refresh). */
    public static void markOverlayDirty() { overlayDirty = true; }

    /** Alias compat. */
    public static void markBaseDirty() { markOverlayDirty(); }

    /** Consomme le dirty flag (MapPanel.render). */
    public static boolean consumeBaseDirty() {
        boolean d = overlayDirty;
        overlayDirty = false;
        return d;
    }

    // =================================================
    // SELECTED BUILDING
    // =================================================
    public static void selectBuilding(String buildingId) {
        selectedBuildingId = normalizeId(buildingId);
        resetLinkSelection();
        markOverlayDirty(); // ✅ sélection change => FULL rebuild OK
    }

    public static String getSelectedBuildingId() { return selectedBuildingId; }

    // =================================================
    // EXISTING BUILDINGS
    // =================================================
    private static int getExistingBuildingsTotal(int cantonId) {
        if (cantonId <= 0) return 0;
        if (!CantonDistributionService.isLoaded()) return 0;

        Map<String, Long> m = CantonDistributionService.getCantonBuildings(cantonId);
        if (m == null || m.isEmpty()) return 0;

        int sum = 0;
        for (Long v : m.values()) {
            if (v == null) continue;
            sum += (int) Math.max(0L, v);
        }
        return sum;
    }

    // =================================================
    // QUEUE ADD/REMOVE (via selected)
    // =================================================
    public static void queueAdd(int cantonId, int delta) {
        String bid = selectedBuildingId;
        if (delta <= 0 || cantonId <= 0 || bid == null) return;
        queueAdd(cantonId, bid, delta);
    }

    public static void queueRemove(int cantonId, int delta) {
        String bid = selectedBuildingId;
        if (delta <= 0 || cantonId <= 0 || bid == null) return;
        queueRemove(cantonId, bid, delta);
    }

    // =================================================
    // QUEUE ADD/REMOVE (explicit)
    // =================================================
    public static void queueAdd(int cantonId, String buildingId, int delta) {
        if (delta <= 0 || cantonId <= 0) return;

        String bid = normalizeId(buildingId);
        if (bid == null) return;

        // link-building => pas de queue
        if (isLinkId(bid)) {
            setPreview(cantonId, bid, 0, getExistingBuildingsTotal(cantonId) + getQueuedCount(cantonId));
            return;
        }

        synchronized (queue) {
            int existing = getExistingBuildingsTotal(cantonId);
            int queuedBefore = getQueuedCountUnsafe(cantonId);
            int totalBefore = existing + queuedBefore;

            if (existing >= MAX_BUILDINGS_PER_CANTON) {
                setPreview(cantonId, bid, 0, existing);
                return;
            }

            int available = MAX_BUILDINGS_PER_CANTON - totalBefore;
            if (available <= 0) {
                setPreview(cantonId, bid, 0, totalBefore);
                return;
            }

            int add = Math.min(delta, available);

            Map<String, Integer> m = queue.computeIfAbsent(cantonId, k -> new HashMap<>());
            int cur = Math.max(0, m.getOrDefault(bid, 0));
            m.put(bid, cur + add);

            // ✅ PERF: PAS de overlayDirty ici
            int totalAfter = existing + getQueuedCountUnsafe(cantonId);
            setPreview(cantonId, bid, add, totalAfter);
        }
    }

    public static void queueRemove(int cantonId, String buildingId, int delta) {
        if (delta <= 0 || cantonId <= 0) return;

        String bid = normalizeId(buildingId);
        if (bid == null) return;

        if (isLinkId(bid)) return;

        synchronized (queue) {
            Map<String, Integer> m = queue.get(cantonId);
            if (m == null || m.isEmpty()) return;

            int cur = Math.max(0, m.getOrDefault(bid, 0));
            if (cur <= 0) return;

            int removed = Math.min(delta, cur);
            int next = cur - removed;

            if (next <= 0) m.remove(bid);
            else m.put(bid, next);

            if (m.isEmpty()) queue.remove(cantonId);

            // ✅ PERF: PAS de overlayDirty ici
            int existing = getExistingBuildingsTotal(cantonId);
            int totalAfter = existing + getQueuedCountUnsafe(cantonId);
            setPreview(cantonId, bid, -removed, totalAfter);
        }
    }

    // =================================================
    // ✅ REQUIRED BY PIPELINE
    // Retire 1 unité d’un building dans la queue et retourne son id.
    // ✅ FIX PERF : NE DOIT PAS déclencher FULL overlay rebuild.
    // =================================================
    public static String pollNextBuildingForCanton(int cantonId) {
        if (cantonId <= 0) return null;

        synchronized (queue) {
            Map<String, Integer> per = queue.get(cantonId);
            if (per == null || per.isEmpty()) return null;

            String chosen = null;
            for (String k : new TreeSet<>(per.keySet())) {
                int qty = per.getOrDefault(k, 0);
                if (qty > 0) { chosen = k; break; }
            }
            if (chosen == null) return null;

            int cur = per.getOrDefault(chosen, 0);
            cur--;
            if (cur <= 0) per.remove(chosen);
            else per.put(chosen, cur);

            if (per.isEmpty()) queue.remove(cantonId);

            // ✅ IMPORTANT:
            // Ne PAS appeler markOverlayDirty() ici.
            // Le repaint partiel est géré par MapPanel au clic (+1/-1).
            // Le pipeline ne doit pas forcer un FULL rebuild à chaque clic.
            return chosen;
        }
    }

    // =================================================
    // COMPAT
    // =================================================
    public static boolean queueAddIfPossible(int cantonId, int delta) {
        if (delta <= 0 || cantonId <= 0) return false;

        String bid = selectedBuildingId;
        if (bid == null) {
            int total = getExistingBuildingsTotal(cantonId) + getQueuedCount(cantonId);
            setPreview(cantonId, null, 0, total);
            return false;
        }

        if (isLinkId(bid)) {
            int total = getExistingBuildingsTotal(cantonId) + getQueuedCount(cantonId);
            setPreview(cantonId, bid, 0, total);
            return false;
        }

        queueAdd(cantonId, bid, delta);

        return lastCantonId == cantonId
                && bid.equals(lastBuildingId)
                && lastDelta > 0;
    }

    public static boolean queueAddIfPossible(int cantonId, String buildingId, int delta) {
        if (delta <= 0 || cantonId <= 0) return false;

        String bid = normalizeId(buildingId);
        if (bid == null) return false;

        if (isLinkId(bid)) return false;

        queueAdd(cantonId, bid, delta);

        return lastCantonId == cantonId
                && bid.equals(lastBuildingId)
                && lastDelta > 0;
    }

    // =================================================
    // COUNTS
    // =================================================
    public static int getQueuedCount(int cantonId) {
        if (cantonId <= 0) return 0;
        synchronized (queue) {
            return getQueuedCountUnsafe(cantonId);
        }
    }

    private static int getQueuedCountUnsafe(int cantonId) {
        Map<String, Integer> m = queue.get(cantonId);
        if (m == null || m.isEmpty()) return 0;
        int sum = 0;
        for (int v : m.values()) sum += Math.max(0, v);
        return sum;
    }

    public static int getQueuedCount(int cantonId, String buildingId) {
        if (cantonId <= 0) return 0;
        String bid = normalizeId(buildingId);
        if (bid == null) return 0;

        synchronized (queue) {
            Map<String, Integer> m = queue.get(cantonId);
            if (m == null || m.isEmpty()) return 0;
            return Math.max(0, m.getOrDefault(bid, 0));
        }
    }

    public static Set<Integer> getQueuedCantonsView() {
        synchronized (queue) {
            if (queue.isEmpty()) return Collections.emptySet();
            return Collections.unmodifiableSet(new HashSet<>(queue.keySet()));
        }
    }

    public static Map<Integer, Map<String, Integer>> snapshotQueue() {
        synchronized (queue) {
            if (queue.isEmpty()) return Collections.emptyMap();

            Map<Integer, Map<String, Integer>> out = new LinkedHashMap<>();
            List<Integer> cantons = new ArrayList<>(queue.keySet());
            Collections.sort(cantons);

            for (Integer cId : cantons) {
                if (cId == null || cId <= 0) continue;

                Map<String, Integer> per = queue.get(cId);
                if (per == null || per.isEmpty()) continue;

                Map<String, Integer> copy = new LinkedHashMap<>();
                List<String> bids = new ArrayList<>(per.keySet());
                bids.removeIf(Objects::isNull);
                bids.sort(String::compareToIgnoreCase);

                for (String raw : bids) {
                    String bid = normalizeId(raw);
                    if (bid == null) continue;

                    int v = Math.max(0, per.getOrDefault(raw, 0));
                    if (v > 0) copy.put(bid, v);
                }

                if (!copy.isEmpty()) out.put(cId, copy);
            }

            return out.isEmpty() ? Collections.emptyMap() : out;
        }
    }

    public static int debugExistingTotal(int cantonId) {
        return getExistingBuildingsTotal(cantonId);
    }

    // =================================================
    // HELPERS
    // =================================================
    private static String normalizeId(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private static boolean isLinkId(String id) {
        if (id == null) return false;
        return "highway".equalsIgnoreCase(id)
                || "railway".equalsIgnoreCase(id)
                || "subway".equalsIgnoreCase(id);
    }
}
