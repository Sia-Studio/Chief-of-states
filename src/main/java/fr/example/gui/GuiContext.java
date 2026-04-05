// file: src/main/java/fr/example/gui/GuiContext.java
package fr.example.gui;

import fr.example.conditions.ConditionContext;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * GuiContext — COS WM (STABLE)
 *
 * Fix LAKULAK:
 * - pas de CME pendant render
 * - snapshot immutable pour resolve()
 *
 * Optim:
 * - resolve() n'alloue/tri PLUS à chaque appel
 * - lecture via snapshot (lock quasi jamais pris en render)
 *
 * ✅ RÈGLE STABLE COS WM :
 * - GuiContext NE traduit PAS
 * - il stocke des valeurs brutes / clés / bindings
 * - la traduction doit être faite au moment du draw
 */
public final class GuiContext {

    // =================================================
    // THREAD SAFETY (LAKULAK FIX)
    // =================================================
    private static final Object LOCK = new Object();

    // =================================================
    // GUI VALUES (STRING)
    // =================================================
    private static final Map<String, String> values = new HashMap<>();

    // =================================================
    // GUI DATASETS / OBJECTS
    // =================================================
    private static final Map<String, Object> datasets = new HashMap<>();

    // =================================================
    // CONDITIONS
    // =================================================
    private static final ConditionContext conditionContext = new ConditionContext();

    // =================================================
    // INPUT (FRAME)
    // =================================================
    private static volatile boolean mouseConsumed = false;
    private static final Set<String> clickedButtons = new HashSet<>();

    public static boolean DEBUG_CLICK_ZONES = true;
    private static volatile boolean debugGui = false;

    // =================================================
    // INLINE BINDING @key (tooltips / texts YML)
    // =================================================
    private static final Pattern INLINE_BINDING =
            Pattern.compile("@([a-zA-Z0-9_\\.]+)");

    // =================================================
    // ✅ RESOLVE SNAPSHOT CACHE (PERF)
    // =================================================
    private static volatile boolean valuesDirty = true;

    /** snapshot immutable pour reads sans lock */
    private static volatile Map<String, String> valuesSnap = Map.of();

    /** entries triées (long keys first) pour resolve() */
    private static volatile List<Map.Entry<String, String>> resolveEntries = List.of();

    private GuiContext() {}

    // =================================================
    // INTERNAL — SNAPSHOT REBUILD
    // =================================================
    private static void markDirty() {
        valuesDirty = true;
    }

    private static void rebuildSnapshotIfNeeded() {
        if (!valuesDirty) return;

        synchronized (LOCK) {
            if (!valuesDirty) return;

            Map<String, String> snap = new HashMap<>(values);
            valuesSnap = Collections.unmodifiableMap(snap);

            ArrayList<Map.Entry<String, String>> entries = new ArrayList<>(snap.entrySet());
            entries.sort((a, b) -> Integer.compare(
                    (b.getKey() == null ? 0 : b.getKey().length()),
                    (a.getKey() == null ? 0 : a.getKey().length())
            ));
            resolveEntries = Collections.unmodifiableList(entries);

            valuesDirty = false;
        }
    }

    // =================================================
    // INLINE @bindings (regex) — RAPIDE / SAFE
    // =================================================
    public static String resolveInlineBindings(String raw) {
        if (raw == null) return null;
        if (raw.indexOf('@') < 0) return raw;

        rebuildSnapshotIfNeeded();
        Map<String, String> snap = valuesSnap;

        Matcher m = INLINE_BINDING.matcher(raw);
        StringBuffer sb = new StringBuffer();

        while (m.find()) {
            String key = m.group(1);
            String v = snap.get(key);
            if (v == null) v = "";
            m.appendReplacement(sb, Matcher.quoteReplacement(v));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    // =================================================
    // SNAPSHOT / RESTORE (popups stack)
    // =================================================
    public static final class Snapshot {
        private final Map<String, String> valuesSnap;
        private final Map<String, Object> datasetsSnap;

        private Snapshot(Map<String, String> v, Map<String, Object> d) {
            this.valuesSnap = v;
            this.datasetsSnap = d;
        }
    }

    public static Snapshot snapshotAll() {
        synchronized (LOCK) {
            return new Snapshot(new HashMap<>(values), new HashMap<>(datasets));
        }
    }

    public static void restoreAll(Snapshot snap) {
        if (snap == null) return;
        synchronized (LOCK) {
            values.clear();
            values.putAll(snap.valuesSnap);

            datasets.clear();
            datasets.putAll(snap.datasetsSnap);

            markDirty();
        }
    }

    // =================================================
    // CLEAR PREFIX (lists / refresh)
    // =================================================
    public static void clearPrefix(String prefix) {
        if (prefix == null || prefix.isBlank()) return;

        synchronized (LOCK) {
            Iterator<String> it = values.keySet().iterator();
            while (it.hasNext()) {
                String key = it.next();
                if (key != null && key.startsWith(prefix)) {
                    it.remove();
                }
            }
            markDirty();
        }

        if (debugGui) {
            System.out.println("[GUI][CTX] Cleared prefix: " + prefix);
        }
    }

    // =================================================
    // DATA – STRING (CORE API)
    // =================================================
    public static void set(String key, String value) {
        if (key == null) return;
        synchronized (LOCK) {
            values.put(key, value);
            markDirty();
        }
    }

    public static String get(String key) {
        if (key == null) return null;
        rebuildSnapshotIfNeeded();
        return valuesSnap.get(key);
    }

    public static String getOrDefault(String key, String def) {
        if (key == null) return def;
        rebuildSnapshotIfNeeded();
        return valuesSnap.getOrDefault(key, def);
    }

    public static boolean has(String key) {
        if (key == null) return false;
        rebuildSnapshotIfNeeded();
        return valuesSnap.containsKey(key);
    }

    public static void remove(String key) {
        if (key == null) return;
        synchronized (LOCK) {
            values.remove(key);
            markDirty();
        }
    }

    public static void clearAllValues() {
        synchronized (LOCK) {
            values.clear();
            markDirty();
        }
    }

    // =================================================
    // DATA – TYPÉS
    // =================================================
    public static int getInt(String key, int def) {
        String v = getResolved(key);
        if (v == null) return def;
        try { return Integer.parseInt(v.trim()); } catch (Exception e) { return def; }
    }

    public static long getLong(String key, long def) {
        String v = getResolved(key);
        if (v == null) return def;
        try { return Long.parseLong(v.trim()); } catch (Exception e) { return def; }
    }

    public static float getFloat(String key, float def) {
        String v = getResolved(key);
        if (v == null) return def;
        try { return Float.parseFloat(v.trim()); } catch (Exception e) { return def; }
    }

    public static double getDouble(String key, double def) {
        String v = getResolved(key);
        if (v == null) return def;
        try { return Double.parseDouble(v.trim()); } catch (Exception e) { return def; }
    }

    public static boolean getBoolean(String key, boolean def) {
        String v = getResolved(key);
        if (v == null) return def;
        String t = v.trim();
        if (t.equalsIgnoreCase("true")) return true;
        if (t.equalsIgnoreCase("false")) return false;
        if (t.equals("1")) return true;
        if (t.equals("0")) return false;
        return def;
    }

    // =================================================
    // DATASETS / OBJECTS
    // =================================================
    public static void setDataset(String id, Object dataset) {
        if (id == null) return;

        synchronized (LOCK) {
            if (dataset == null) datasets.remove(id);
            else datasets.put(id, dataset);
        }

        if (debugGui) {
            System.out.println("[GUI][CTX] setDataset id=" + id + " -> " +
                    (dataset == null ? "null" : dataset.getClass().getSimpleName()));
        }
    }

    @SuppressWarnings("unchecked")
    public static <T> T getDataset(String id) {
        if (id == null) return null;
        synchronized (LOCK) {
            return (T) datasets.get(id);
        }
    }

    public static void clearDataset(String id) {
        if (id == null) return;
        synchronized (LOCK) {
            datasets.remove(id);
        }
    }

    public static void clearAllDatasets() {
        synchronized (LOCK) {
            datasets.clear();
        }
    }

    // compat alias
    public static void setObject(String id, Object obj) { setDataset(id, obj); }
    public static <T> T getObject(String id) { return getDataset(id); }
    public static void clearObject(String id) { clearDataset(id); }

    // =================================================
    // RESOLVE (@bindings)
    // =================================================
    public static String resolve(String raw) {
        if (raw == null || raw.isBlank()) return raw;

        rebuildSnapshotIfNeeded();
        String result = raw;

        for (Map.Entry<String, String> e : resolveEntries) {
            String k = e.getKey();
            String v = e.getValue();
            if (k == null || v == null) continue;
            result = result.replace("@" + k, v);
        }
        return result;
    }

    public static String getResolved(String key) {
        if (key == null) return null;

        rebuildSnapshotIfNeeded();
        Map<String, String> snap = valuesSnap;

        String cur = snap.get(key);
        if (cur == null) return null;

        cur = cur.trim();
        int guard = 0;

        while (cur.startsWith("@") && guard < 16) {
            String k2 = cur.substring(1).trim();
            if (k2.isEmpty()) break;

            String v2 = snap.get(k2);
            if (v2 == null) break;

            cur = v2.trim();
            guard++;
        }

        return cur;
    }

    public static String resolveInline(String raw) {
        if (raw == null) return null;
        String r = raw.trim();
        if (r.isEmpty()) return r;

        if (r.contains("@")) r = resolve(r);

        if (r.startsWith("@") && r.indexOf(' ') < 0) {
            String k = r.substring(1).trim();
            String v = getResolved(k);
            if (v != null) return v;
        }
        return r;
    }

    // =================================================
    // CONDITIONS
    // =================================================
    public static ConditionContext getConditionContext() { return conditionContext; }

    // =================================================
    // INPUT SOURIS
    // =================================================
    public static void consumeMouse() { mouseConsumed = true; }
    public static boolean isMouseConsumed() { return mouseConsumed; }

    // =================================================
    // BOUTONS
    // =================================================
    public static void triggerButton(String id) {
        if (id == null) return;
        synchronized (LOCK) {
            clickedButtons.add(id);
        }
    }

    public static boolean isButtonClicked(String id) {
        if (id == null) return false;
        synchronized (LOCK) {
            return clickedButtons.remove(id);
        }
    }

    public static boolean consumeButton(String id) { return isButtonClicked(id); }

    public static Set<String> consumeClickedButtons() {
        synchronized (LOCK) {
            if (clickedButtons.isEmpty()) return Collections.emptySet();
            Set<String> out = new HashSet<>(clickedButtons);
            clickedButtons.clear();
            return out;
        }
    }

    public static Set<String> peekClickedButtons() {
        synchronized (LOCK) {
            if (clickedButtons.isEmpty()) return Collections.emptySet();
            return Collections.unmodifiableSet(new HashSet<>(clickedButtons));
        }
    }

    // =================================================
    // FRAME MOUSE (compat)
    // =================================================
    private static volatile int MOUSE_X, MOUSE_Y;
    private static volatile boolean MOUSE_LEFT_DOWN;

    public static void setFrameMouse(int x, int y, boolean leftDown) {
        MOUSE_X = x;
        MOUSE_Y = y;
        MOUSE_LEFT_DOWN = leftDown;
    }

    public static int getMouseX() { return MOUSE_X; }
    public static int getMouseY() { return MOUSE_Y; }
    public static boolean isMouseLeftDown() { return MOUSE_LEFT_DOWN; }

    // =================================================
    // FRAME RESET
    // =================================================
    public static void resetFrameInput() {
        mouseConsumed = false;
        synchronized (LOCK) {
            clickedButtons.clear();
        }
        // datasets non reset
    }

    // =================================================
    // DEBUG
    // =================================================
    public static boolean isDebugGuiEnabled() { return debugGui; }
    public static void setDebugGuiEnabled(boolean enabled) { debugGui = enabled; }

    public static Map<String, String> debugSnapshot() {
        rebuildSnapshotIfNeeded();
        return valuesSnap;
    }
}