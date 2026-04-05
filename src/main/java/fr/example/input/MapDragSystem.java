// file: src/main/java/fr/example/input/MapDragSystem.java
package fr.example.input;

import fr.example.map.MapPanel;
import org.lwjgl.glfw.GLFW;

/**
 * Gestion du drag caméra.
 *
 * RÈGLES :
 * - clic gauche = pan
 * - clic molette + déplacement souris = rotation Y
 * - CTRL + clic molette + déplacement souris = rotation Z
 * - le drag NE démarre PAS au press
 * - il démarre uniquement après un MOVE réel
 * - cancel() STOPPE immédiatement toute interaction
 */
public final class MapDragSystem {

    private static final double DRAG_THRESHOLD = 3.0;

    private final MapPanel panel;

    // =========================
    // LEFT DRAG (PAN)
    // =========================
    private boolean leftPressed = false;
    private boolean dragging = false;

    private double pressX;
    private double pressY;

    // =========================
    // MIDDLE DRAG (ROTATIONS)
    // =========================
    private boolean middlePressed = false;
    private boolean rotating = false;

    private double middlePressX;
    private double middlePressY;

    private double lastMiddleX;
    private double lastMiddleY;

    public MapDragSystem(MapPanel panel) {
        this.panel = panel;
    }

    // =========================
    // PRESS
    // =========================
    public void onPress(int button, double x, double y) {

        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            leftPressed = true;
            dragging = false;

            pressX = x;
            pressY = y;

            panel.onLeftPress(x, y);
            return;
        }

        if (button == GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
            middlePressed = true;
            rotating = false;

            middlePressX = x;
            middlePressY = y;

            lastMiddleX = x;
            lastMiddleY = y;
        }
    }

    // =========================
    // MOVE
    // =========================
    public void onMove(double x, double y) {

        // ---------------------------------
        // Rotation molette
        // ---------------------------------
        if (middlePressed) {
            long window = panel.getCurrentWindow();
            boolean ctrlDown =
                    window != 0 &&
                            (GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_CONTROL) == GLFW.GLFW_PRESS
                                    || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_CONTROL) == GLFW.GLFW_PRESS);

            double dx0 = Math.abs(x - middlePressX);
            double dy0 = Math.abs(y - middlePressY);

            if (!rotating && (dx0 > DRAG_THRESHOLD || dy0 > DRAG_THRESHOLD)) {
                rotating = true;
                lastMiddleX = x;
                lastMiddleY = y;
            }

            if (rotating) {
                double dx = x - lastMiddleX;
                double dy = y - lastMiddleY;

                if (ctrlDown) {
                    panel.getCamera().rotateZ(
                            (float) (dx * fr.example.map.mappanelgroup.MapCamera.ROTATION_SENSITIVITY_Z)
                    );
                } else {
                    panel.getCamera().rotateY(
                            (float) (-dy * fr.example.map.mappanelgroup.MapCamera.ROTATION_SENSITIVITY_Y)
                    );
                }

                lastMiddleX = x;
                lastMiddleY = y;
            }
            return;
        }

        // ---------------------------------
        // Pan clic gauche
        // ---------------------------------
        if (!leftPressed) return;

        double dx = Math.abs(x - pressX);
        double dy = Math.abs(y - pressY);

        if (!dragging && (dx > DRAG_THRESHOLD || dy > DRAG_THRESHOLD)) {
            dragging = true;
        }

        if (dragging) {
            panel.dragCamera(x, y);
        }
    }

    // =========================
    // RELEASE
    // =========================
    public void onRelease(int button) {

        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            leftPressed = false;
            dragging = false;
            panel.onLeftRelease(pressX, pressY);
            return;
        }

        if (button == GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
            middlePressed = false;
            rotating = false;
        }
    }

    // =========================
    // CANCEL (GUI / FOCUS LOST)
    // =========================
    public void cancel() {
        if (leftPressed || dragging) {
            leftPressed = false;
            dragging = false;
            panel.onLeftRelease(pressX, pressY);
        }

        middlePressed = false;
        rotating = false;
    }
}