package fr.example.map.mappanelgroup;

import fr.example.gui.GuiContext;
import fr.example.gui.GuiManager;
import fr.example.map.State;
import fr.example.map.StateMapRenderer;
import org.lwjgl.glfw.GLFW;

public final class MapHoverSystem {

    private State hoveredState;
    private Integer hoveredCanton;

    public void update(
            long window,
            StateMapRenderer renderer,
            MapCamera camera,
            int mapW,
            int mapH
    ) {
        if (window == 0 || renderer == null || camera == null) {
            hoveredState = null;
            hoveredCanton = null;
            return;
        }

        double[] mx = new double[1];
        double[] my = new double[1];
        GLFW.glfwGetCursorPos(window, mx, my);

        double[] fb = MapCoordinateHelper.windowToFramebuffer(window, mx[0], my[0]);
        double fbX = fb[0];
        double fbY = fb[1];

        if (GuiContext.isMouseConsumed() || GuiManager.isMouseOverGuiFramebuffer(fbX, fbY)) {
            hoveredState = null;
            hoveredCanton = null;
            return;
        }

        // =========================
        // ✅ NOUVEAU : inverse caméra COMPLET
        // =========================
        float[] world = screenToWorld(
                (float) fbX,
                (float) fbY,
                mapW,
                mapH,
                camera
        );

        if (world == null) {
            hoveredState = null;
            hoveredCanton = null;
            return;
        }

        int wx = (int) world[0];
        int wy = (int) world[1];

        hoveredState = renderer.getStateAtPixel(wx, wy);
        hoveredCanton = renderer.getCantonAtPixel(wx, wy);

        if (hoveredState == null || hoveredCanton == null) {
            hoveredState = null;
            hoveredCanton = null;
        }
    }

    // =========================
    // ✅ INVERSE ROTATION + ZOOM + TRANSLATION
    // =========================
    private float[] screenToWorld(
            float screenX,
            float screenY,
            int mapW,
            int mapH,
            MapCamera camera
    ) {
        float cx = mapW * 0.5f;
        float cy = mapH * 0.5f;

        float x = screenX - cx;
        float y = screenY - cy;

        float invZoom = 1f / Math.max(0.0001f, camera.getZoom());
        x *= invZoom;
        y *= invZoom;

        float ang = (float) Math.toRadians(-camera.getRotationZ());
        float cos = (float) Math.cos(ang);
        float sin = (float) Math.sin(ang);

        float rx = x * cos - y * sin;
        float ry = x * sin + y * cos;

        rx += camera.getCamX();
        ry += camera.getCamY();

        return new float[]{rx, ry};
    }

    public State getHoveredState() {
        return hoveredState;
    }

    public Integer getHoveredCanton() {
        return hoveredCanton;
    }
}