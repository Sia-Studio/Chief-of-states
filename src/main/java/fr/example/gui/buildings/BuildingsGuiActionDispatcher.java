// file: src/main/java/fr/example/gui/buildings/BuildingsGuiActionDispatcher.java
package fr.example.gui.buildings;

import fr.example.buildings.BuildingService;
import fr.example.buildings.construction.ConstructionMode;
import fr.example.gui.GuiContext;
import fr.example.gui.GuiManager;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/**
 * BuildingsGuiActionDispatcher — COS WM (STABLE)
 *
 * Règles:
 * - open.buildings => open + sanitize + update (garantit bindings rows.@i.id)
 * - build mode => ConstructionMode.selectBuilding + setActive(true)
 * - queue buttons => support buildings.queue.inc/dec.<cantonId>.<buildingId>
 */
public final class BuildingsGuiActionDispatcher {

    private BuildingsGuiActionDispatcher() {}

    private static final String OPEN_1 = "buildings_open";
    private static final String OPEN_2 = "open.buildings";

    private static final String ACT_OPEN_PREFIX = "buildings.open.";
    private static final String ACT_INC_PREFIX  = "buildings.inc.";
    private static final String ACT_DEC_PREFIX  = "buildings.dec.";

    private static final String ACT_MODE_EXIT   = "buildings.mode.exit";
    private static final String ACT_MODE_START  = "buildings.mode.start.";

    // ✅ queue row buttons
    private static final String ACT_QUEUE_INC_PREFIX = "buildings.queue.inc.";
    private static final String ACT_QUEUE_DEC_PREFIX = "buildings.queue.dec.";

    // ✅ anti double-trigger (simple)
    private static String lastAction = null;
    private static long lastActionAtMs = 0L;
    private static final long DEDUP_MS = 60L;

    public static void handle(String raw) {

        if (raw == null || raw.isBlank()) return;

        // ✅ ensure defs loaded (idempotent)
        BuildingService.loadAll();

        final String action = resolveActionSafe(raw);
        if (action == null || action.isBlank()) return;

        // ✅ anti double trigger (même action en rafale)
        long now = System.currentTimeMillis();
        if (action.equals(lastAction) && (now - lastActionAtMs) <= DEDUP_MS) {
            return;
        }
        lastAction = action;
        lastActionAtMs = now;

        // =================================================
        // OPEN GUI (CRITIQUE: open -> sanitize -> update)
        // =================================================
        if (OPEN_1.equals(action) || OPEN_2.equals(action)) {
            GuiManager.open("buildings");
            try { BuildingsGuiController.sanitizeForOpen(); } catch (Throwable ignored) {}
            safeUpdate();
            return;
        }

        // =================================================
        // EXIT MODE
        // =================================================
        if (ACT_MODE_EXIT.equals(action)) {
            exitMode();
            safeUpdate();
            return;
        }

        // =================================================
        // QUEUE +/-  (format: buildings.queue.inc.<cantonId>.<buildingId>)
        // =================================================
        if (action.startsWith(ACT_QUEUE_INC_PREFIX)) {
            String payload = action.substring(ACT_QUEUE_INC_PREFIX.length()).trim();
            handleQueueDelta(payload, +1);
            safeUpdate();
            return;
        }

        if (action.startsWith(ACT_QUEUE_DEC_PREFIX)) {
            String payload = action.substring(ACT_QUEUE_DEC_PREFIX.length()).trim();
            handleQueueDelta(payload, -1);
            safeUpdate();
            return;
        }

        // =================================================
        // START MODE explicit
        // =================================================
        if (action.startsWith(ACT_MODE_START)) {
            String id = action.substring(ACT_MODE_START.length()).trim();
            if (!id.isBlank()) {
                if (BuildingService.get(id) == null) {
                    System.out.println("[BUILD][GUI] ignore unknown buildingId=" + id
                            + " (bindings not injected? action used @i?)");
                    return;
                }
                enterMode(id);
            }
            safeUpdate();
            return;
        }

        // =================================================
        // OPEN DETAILS (optional)
        // =================================================
        if (action.startsWith(ACT_OPEN_PREFIX)) {
            String id = action.substring(ACT_OPEN_PREFIX.length()).trim();
            if (!id.isBlank()) {
                GuiContext.set("buildings.selected_building", id);
            }
            safeUpdate();
            return;
        }

        // =================================================
        // "+" => enter construction mode for building id
        // =================================================
        if (action.startsWith(ACT_INC_PREFIX)) {
            String id = action.substring(ACT_INC_PREFIX.length()).trim();
            if (!id.isBlank()) {
                if (BuildingService.get(id) == null) {
                    System.out.println("[BUILD][GUI] ignore unknown buildingId=" + id
                            + " (bindings not injected? action used @i?)");
                    return;
                }
                enterMode(id);
            }
            safeUpdate();
            return;
        }

        // =================================================
        // "-" => optional downgrade
        // =================================================
        if (action.startsWith(ACT_DEC_PREFIX)) {
            String id = action.substring(ACT_DEC_PREFIX.length()).trim();
            if (!id.isBlank()) {
                if (BuildingService.get(id) == null) {
                    System.out.println("[BUILD][GUI] ignore unknown buildingId=" + id
                            + " (bindings not injected? action used @i?)");
                    return;
                }
                changeLevelSelectedCantonReflection(id, -1);
            }
            safeUpdate();
        }
    }

    // =================================================
    // QUEUE DELTA HANDLER
    // =================================================
    private static void handleQueueDelta(String payload, int delta) {
        if (payload == null || payload.isBlank()) return;

        // attendu: "<cantonId>.<buildingId>"
        String[] parts = payload.split("\\.");
        if (parts.length < 2) return;

        int cantonId = -1;
        try { cantonId = Integer.parseInt(parts[0].trim()); } catch (Exception ignored) {}
        if (cantonId <= 0) return;

        String buildingId = parts[1].trim();
        if (buildingId.isBlank()) return;

        if (BuildingService.get(buildingId) == null) {
            System.out.println("[BUILD][GUI] queue ignore unknown buildingId=" + buildingId);
            return;
        }

        // on applique sur la queue du mode (pas besoin d’être en mode actif)
        if (delta > 0) {
            ConstructionMode.selectBuilding(buildingId);
            ConstructionMode.setActive(true);
            ConstructionMode.queueAddIfPossible(cantonId, 1);
        } else {
            ConstructionMode.queueRemove(cantonId, 1);
        }

        ConstructionMode.markOverlayDirty();
    }

    // =================================================
    // MODE ENTER/EXIT
    // =================================================
    private static void enterMode(String buildingId) {

        String bid = (buildingId == null) ? "" : buildingId.trim();
        if (bid.isBlank()) return;

        ConstructionMode.selectBuilding(bid);
        ConstructionMode.setActive(true);
        ConstructionMode.markOverlayDirty();

        GuiContext.set("buildings.active_building", bid);
        GuiContext.set("buildings.subtitle",
                "Mode construction : " + bid + " — clic gauche +1 / clic droit -1 sur un canton");
    }

    private static void exitMode() {

        ConstructionMode.selectBuilding(null);
        ConstructionMode.setActive(false);
        ConstructionMode.markOverlayDirty();

        GuiContext.set("buildings.active_building", "");
        GuiContext.set("buildings.subtitle", "Construction");
    }

    private static void safeUpdate() {
        try {
            BuildingsGuiController.update();
        } catch (Exception ignored) {}
    }

    // =================================================
    // ACTION RESOLVE (@bindings)
    // =================================================
    private static String resolveActionSafe(String raw) {

        String s = raw.trim();
        if (s.isEmpty()) return s;

        if (!s.contains("@")) return s;

        try {
            return GuiContext.resolveInline(s).trim();
        } catch (Throwable ignored) {}

        return GuiContext.resolve(s).trim();
    }

    // =================================================
    // OPTIONAL DOWNGRADE ON SELECTED CANTON (reflection-safe)
    // =================================================
    @SuppressWarnings("unchecked")
    private static void changeLevelSelectedCantonReflection(String buildingId, int delta) {

        if (buildingId == null || buildingId.isBlank()) return;

        String cantonId = getSelectedCantonIdReflection();
        if (cantonId == null || cantonId.isBlank()) return;

        Object svc = getCantonDistributionServiceReflection();
        if (svc == null) return;

        try {
            Method getLevels = svc.getClass().getMethod("getBuildingsLevels", String.class);
            Object v = getLevels.invoke(svc, cantonId);

            Map<String, Long> levels = new HashMap<>();
            if (v instanceof Map<?, ?> mm) {
                for (Map.Entry<?, ?> e : mm.entrySet()) {
                    if (e.getKey() == null) continue;
                    String k = e.getKey().toString();
                    Object vv = e.getValue();
                    long lvl = (vv instanceof Number n) ? n.longValue() : 0L;
                    levels.put(k, Math.max(0L, lvl));
                }
            }

            long cur = Math.max(0L, levels.getOrDefault(buildingId, 0L));
            long next = Math.max(0L, cur + delta);
            levels.put(buildingId, next);

            if (invokeOn(svc, "setBuildingsLevels",
                    new Class[]{String.class, Map.class},
                    new Object[]{cantonId, levels})) {
                return;
            }

            invokeOn(svc, "setBuildingLevel",
                    new Class[]{String.class, String.class, long.class},
                    new Object[]{cantonId, buildingId, next});

        } catch (Exception ignored) {}
    }

    private static String getSelectedCantonIdReflection() {
        try {
            Class<?> gc = Class.forName("fr.example.GameContext");

            Object v = invokeStatic(gc, "getSelectedCantonId", new Class[]{}, new Object[]{});
            if (v != null) return v.toString();

            Object canton = invokeStatic(gc, "getSelectedCanton", new Class[]{}, new Object[]{});
            if (canton != null) {
                Object id = invokeOn(canton, "getId", new Class[]{}, new Object[]{});
                if (id != null) return id.toString();
            }

        } catch (Exception ignored) {}
        return null;
    }

    private static Object getCantonDistributionServiceReflection() {
        try {
            Class<?> gc = Class.forName("fr.example.GameContext");
            Object svc = invokeStatic(gc, "getCantonDistributionService", new Class[]{}, new Object[]{});
            if (svc != null) return svc;

            return invokeStatic(gc, "getCantonService", new Class[]{}, new Object[]{});
        } catch (Exception ignored) {}
        return null;
    }

    // =================================================
    // REFLECTION HELPERS
    // =================================================
    private static Object invokeStatic(Class<?> clazz, String method, Class<?>[] sig, Object[] args) {
        try {
            Method m = clazz.getMethod(method, sig);
            return m.invoke(null, args);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static boolean invokeOn(Object obj, String method, Class<?>[] sig, Object[] args) {
        try {
            Method m = obj.getClass().getMethod(method, sig);
            m.invoke(obj, args);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }
}
