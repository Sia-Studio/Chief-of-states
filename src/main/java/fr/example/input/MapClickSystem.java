package fr.example.input;

import fr.example.map.MapPanel;
import org.lwjgl.glfw.GLFW;

/**
 * Système de clic MAP.
 *
 * RÈGLES COS WM :
 * - AUCUNE décision GUI ici
 * - Fonctionne UNIQUEMENT si MapInputController l’autorise
 * - PRESS → UPDATE → RELEASE
 */
public final class MapClickSystem {

    private static final long DOUBLE_CLICK_DELAY_MS = 250;

    private final MapPanel panel;

    // =========================
    // ÉTAT
    // =========================
    private boolean pressed = false;
    private long lastClickTime = 0;

    private int button;
    private double pressX;
    private double pressY;
    private long window;

    public MapClickSystem(MapPanel panel) {
        this.panel = panel;
    }

    // =========================
    // PRESS
    // =========================
    public void onPress(
            int button,
            double x,
            double y,
            long window
    ) {
        this.button = button;
        this.pressX = x;
        this.pressY = y;
        this.window = window;
        this.pressed = true;

        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            panel.onLeftPress(x, y);
        }
    }

    // =========================
    // UPDATE (clic différé)
    // =========================
    public void update() {

        if (!pressed) return;

        // Pour l’instant, rien à faire ici
        // (prévu pour clic maintenu, sélection rectangle, etc.)
    }

    // =========================
    // RELEASE
    // =========================
    public void onRelease(
            int button,
            double x,
            double y,
            long window
    ) {
        if (!pressed) return;

        pressed = false;

        long now = System.currentTimeMillis();

        // =========================
        // CLIC GAUCHE
        // =========================
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {

            // Double clic
            if (now - lastClickTime < DOUBLE_CLICK_DELAY_MS) {
                panel.onLeftDoubleClick(x, y);
                lastClickTime = 0;
                return;
            }

            // Clic simple
            panel.onLeftClick(x, y);
            lastClickTime = now;

            panel.onLeftRelease(x, y);
            return;
        }

        // =========================
        // CLIC DROIT
        // =========================
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            panel.onRightClick(x, y);
        }
    }
}
