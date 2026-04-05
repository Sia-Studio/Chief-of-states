package fr.example.map;

import fr.example.gui.GuiManager;
import fr.example.input.MapClickSystem;
import fr.example.input.MapDragSystem;
import fr.example.input.MapZoomSystem;
import org.lwjgl.glfw.GLFW;

/**
 * Contrôleur d'input MAP.
 *
 * RÈGLES COS WM :
 * - AUCUNE interaction MAP si la souris est sur une zone GUI active
 * - PRESS = intention
 * - RELEASE = décision finale
 * - Revalidation GUI obligatoire
 *
 * FIX CRITIQUE :
 * - On convertit WINDOW -> FRAMEBUFFER (HiDPI)
 * - Ensuite on appelle isMouseOverGuiFramebuffer (PAS isMouseOverGui(window,...))
 *   sinon on double-convertit et la GUI ne bloque plus la map => "double clic"
 *
 * EXTENSION :
 * - clic gauche = pan / clic map
 * - clic molette maintenu + move = rotation Z
 */
public final class MapInputController {

    private final MapClickSystem clickSystem;
    private final MapDragSystem dragSystem;
    private final MapZoomSystem zoomSystem;

    // =========================
    // ÉTAT
    // =========================
    private boolean pressStarted = false;
    private boolean mapCandidate = false;

    private long pressWindow;

    public MapInputController(MapPanel panel) {
        this.clickSystem = new MapClickSystem(panel);
        this.dragSystem  = new MapDragSystem(panel);
        this.zoomSystem  = new MapZoomSystem(panel);
    }

    // =================================================
    // GLFW COORDS -> FRAMEBUFFER COORDS (HiDPI)
    // =================================================
    private static double[] toFramebufferCoords(long window, double x, double y) {

        int[] ww = new int[1];
        int[] wh = new int[1];
        int[] fw = new int[1];
        int[] fh = new int[1];

        GLFW.glfwGetWindowSize(window, ww, wh);
        GLFW.glfwGetFramebufferSize(window, fw, fh);

        int winW = Math.max(1, ww[0]);
        int winH = Math.max(1, wh[0]);
        int fbW  = Math.max(1, fw[0]);
        int fbH  = Math.max(1, fh[0]);

        double sx = x * (fbW / (double) winW);
        double sy = y * (fbH / (double) winH);

        return new double[]{sx, sy};
    }

    // =================================================
    // CALLBACK GLFW — PRESS / RELEASE
    // =================================================
    public void onMouseButton(
            int button,
            int action,
            double x,
            double y,
            long window
    ) {
        if (window == 0) return;

        double[] fb = toFramebufferCoords(window, x, y);
        double mx = fb[0];
        double my = fb[1];

        // =========================
        // PRESS → intention seulement
        // =========================
        if (action == GLFW.GLFW_PRESS) {

            pressStarted = true;
            mapCandidate = false;
            pressWindow = window;

            boolean overGui = GuiManager.isMouseOverGuiFramebuffer(mx, my);

            // 🔒 souris sur GUI => MAP BLOQUÉE
            if (overGui) {
                dragSystem.cancel();
                return;
            }

            mapCandidate = true;

            // ✅ clickSystem seulement pour left/right
            if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT
                    || button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                clickSystem.onPress(button, mx, my, window);
            }

            // ✅ dragSystem gère left + middle
            if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT
                    || button == GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
                dragSystem.onPress(button, mx, my);
            }
            return;
        }

        // =========================
        // RELEASE → décision finale
        // =========================
        if (action == GLFW.GLFW_RELEASE) {

            if (!pressStarted) return;
            pressStarted = false;

            boolean overGuiNow = GuiManager.isMouseOverGuiFramebuffer(mx, my);

            if (overGuiNow) {
                dragSystem.cancel();
                mapCandidate = false;
                return;
            }

            if (mapCandidate) {
                // ✅ click release seulement left/right
                if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT
                        || button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                    clickSystem.onRelease(button, mx, my, window);
                }

                // ✅ drag release left/middle
                if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT
                        || button == GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
                    dragSystem.onRelease(button);
                }
            }

            mapCandidate = false;
        }
    }

    // =================================================
    // UPDATE
    // =================================================
    public void update(long window) {

        if (!mapCandidate) return;
        if (window == 0) return;

        double[] mx = new double[1];
        double[] my = new double[1];
        GLFW.glfwGetCursorPos(window, mx, my);

        double[] fb = toFramebufferCoords(window, mx[0], my[0]);
        double fx = fb[0];
        double fy = fb[1];

        if (GuiManager.isMouseOverGuiFramebuffer(fx, fy)) {
            dragSystem.cancel();
            mapCandidate = false;
            return;
        }

        clickSystem.update();
    }

    // =================================================
    // MOVE
    // =================================================
    public void onMouseMove(double x, double y, long window) {

        if (!mapCandidate) return;
        if (window == 0) return;

        double[] fb = toFramebufferCoords(window, x, y);
        double mx = fb[0];
        double my = fb[1];

        if (GuiManager.isMouseOverGuiFramebuffer(mx, my)) {
            dragSystem.cancel();
            mapCandidate = false;
            return;
        }

        dragSystem.onMove(mx, my);
    }

    // =================================================
    // SCROLL
    // =================================================
    public void onScroll(
            double yOffset,
            long window,
            double mouseX,
            double mouseY
    ) {
        if (window == 0) return;

        double[] fb = toFramebufferCoords(window, mouseX, mouseY);
        double mx = fb[0];
        double my = fb[1];

        if (GuiManager.isMouseOverGuiFramebuffer(mx, my)) {
            return;
        }

        zoomSystem.onScroll(yOffset);
    }
}