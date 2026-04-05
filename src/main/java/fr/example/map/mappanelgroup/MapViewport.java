package fr.example.map.mappanelgroup;

import org.lwjgl.glfw.GLFW;

public final class MapViewport {

    private int screenWidth;
    private int screenHeight;

    public MapViewport(int ignoredW, int ignoredH) {
        // compat API — volontairement ignoré
    }

    // =================================================
    // UPDATE
    // =================================================
    public void update(long window) {

        int[] w = new int[1];
        int[] h = new int[1];
        GLFW.glfwGetFramebufferSize(window, w, h);

        screenWidth  = w[0];
        screenHeight = h[0];
    }

    // =================================================
    // GLFW → WORLD (CAMÉRA)
    // =================================================
    public float[] windowToWorld(
            double mx,
            double my,
            float camX,
            float camY,
            float zoom
    ) {
        float worldX = (float) mx / zoom + camX;
        float worldY = (float) my / zoom + camY;

        return new float[]{worldX, worldY};
    }

    // =================================================
    // GETTERS
    // =================================================
    public int getScreenWidth()  { return screenWidth; }
    public int getScreenHeight() { return screenHeight; }
}
