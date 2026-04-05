// file: src/main/java/fr/example/gui/GuiPopupManager.java
package fr.example.gui;

import fr.example.gui.parser.GuiParser;
import fr.example.ui.NanoVGRenderer;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;

/**
 * GuiPopupManager — couche POPUP au-dessus des tabs et des screens.
 *
 * Règles COS WM:
 * - stack (LIFO)
 * - update/render du TOP uniquement
 * - hit-test sur TOP uniquement
 *
 * ✅ Fix "fond sombre" :
 * - Le dim est PUREMENT VISUEL (NanoVG) et désactivé par défaut.
 * - Aucun state OpenGL n'est touché ici.
 *
 * ✅ Fix multi popups (ex: 2 NP READY le même jour) :
 * - Snapshot/restore du GuiContext par popup (stack).
 */
public final class GuiPopupManager {

    private static final Deque<GuiScreen> POPUPS = new ArrayDeque<>();
    private static final Deque<String> IDS = new ArrayDeque<>();

    // ✅ Snapshot stack (un snapshot par popup)
    private static final Deque<GuiContext.Snapshot> CTX_STACK = new ArrayDeque<>();

    // ✅ DIM (VISUEL) — désactivé par défaut pour éviter "le jeu devient sombre"
    private static boolean DIM_BACKGROUND = false;
    private static float DIM_ALPHA = 0.35f; // 0..1

    private GuiPopupManager() {}

    // =================================================
    // CONFIG (OPTIONNEL)
    // =================================================
    public static void setDimBackground(boolean enabled) {
        DIM_BACKGROUND = enabled;
    }

    public static void setDimAlpha(float alpha) {
        if (Float.isNaN(alpha) || Float.isInfinite(alpha)) return;
        if (alpha < 0f) alpha = 0f;
        if (alpha > 1f) alpha = 1f;
        DIM_ALPHA = alpha;
    }

    public static boolean isDimBackgroundEnabled() {
        return DIM_BACKGROUND;
    }

    public static float getDimAlpha() {
        return DIM_ALPHA;
    }

    // =================================================
    // ACCESS
    // =================================================
    public static boolean hasPopup() {
        return !POPUPS.isEmpty();
    }

    public static String getTopPopupId() {
        return IDS.peek();
    }

    public static GuiScreen getTopPopup() {
        return POPUPS.peek();
    }

    // =================================================
    // OPEN / CLOSE
    // =================================================

    /** Compat : ouvre sans injection dédiée */
    public static void openPopup(String popupId, Path file) {
        openPopup(popupId, file, null);
    }

    /**
     * ✅ Ouvre un popup en snapshot/restore GuiContext.
     * ctx peut contenir les clés du popup (ex: np.popup.*)
     */
    public static void openPopup(String popupId, Path file, Map<String, String> ctx) {
        if (popupId == null || popupId.isBlank() || file == null) return;

        // ✅ snapshot BEFORE injection
        GuiContext.Snapshot snap = GuiContext.snapshotAll();

        // ✅ inject values for this popup (if provided)
        if (ctx != null && !ctx.isEmpty()) {
            for (Map.Entry<String, String> e : ctx.entrySet()) {
                if (e == null) continue;
                String k = e.getKey();
                if (k == null || k.isBlank()) continue;
                GuiContext.set(k, e.getValue());
            }
        }

        GuiScreen popup = GuiParser.parse(file);
        if (popup == null) {
            // restore if parse fails
            GuiContext.restoreAll(snap);
            return;
        }

        // ✅ IMPORTANT : un popup doit être "active"
        popup.setActive(true);

        // Un popup est modal => bloque l'input map
        popup.setBlocksMapInput(true);

        popup.onOpen();

        POPUPS.push(popup);
        IDS.push(popupId);
        CTX_STACK.push(snap);

        System.out.println("[GUI][POPUP] Open popup = " + popupId);
    }

    public static void closeTopPopup() {

        GuiScreen top = POPUPS.poll();
        String id = IDS.poll();
        GuiContext.Snapshot prev = CTX_STACK.poll();

        if (top != null) {
            try { top.onClose(); } catch (Exception ignored) {}
        }

        // ✅ restore previous context (even if top==null, keep safe)
        if (prev != null) {
            GuiContext.restoreAll(prev);
        }

        if (id != null) {
            System.out.println("[GUI][POPUP] Close popup = " + id);
        }
    }

    public static void closeAll() {
        while (!POPUPS.isEmpty()) {
            closeTopPopup();
        }
    }

    // =================================================
    // UPDATE / RENDER
    // =================================================
    public static void update(long window) {
        GuiScreen top = POPUPS.peek();
        if (top == null) return;

        // ✅ safety : certains resets peuvent désactiver l'écran
        if (!top.isActive()) top.setActive(true);

        top.update(window);
    }

    /**
     * OpenGL render : le popup ne doit JAMAIS altérer l'état global.
     * (le dim est en NanoVG uniquement)
     */
    public static void render() {
        GuiScreen top = POPUPS.peek();
        if (top == null) return;
        if (!top.isActive()) return;

        top.render();
    }

    /**
     * NanoVG render : dim optionnel.
     * Si tu veux le dim modal, appelle GuiPopupManager.setDimBackground(true).
     */
    public static void renderNanoVG() {
        GuiScreen top = POPUPS.peek();
        if (top == null) return;
        if (!top.isActive()) return;

        if (DIM_BACKGROUND) {
            int w = GuiManager.getWindowWidth();
            int h = GuiManager.getWindowHeight();
            NanoVGRenderer.drawPanel(0, 0, w, h, DIM_ALPHA);
        }

        top.renderNanoVG();
    }

    // =================================================
    // HIT TEST
    // =================================================
    public static boolean isMouseOverTopPopup(double mx, double my) {
        GuiScreen top = POPUPS.peek();
        return top != null && top.isActive() && top.isMouseOverInteractive(mx, my);
    }
}