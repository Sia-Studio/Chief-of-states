package fr.example.map.mappanelgroup;

import org.lwjgl.glfw.GLFW;

public final class MapCoordinateHelper {

    private MapCoordinateHelper() {}

    public static double[] windowToFramebuffer(long window, double x, double y) {
        if (window == 0) {
            return new double[]{x, y};
        }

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

    public static float[] framebufferToWorld(
            double fbX,
            double fbY,
            int mapW,
            int mapH,
            float camX,
            float camY,
            float zoom
    ) {
        if (zoom <= 0f) return null;

        float worldX = (float) (fbX / zoom) + camX;
        float worldY = (float) (fbY / zoom) + camY;

        if (worldX < 0f || worldY < 0f || worldX >= mapW || worldY >= mapH) {
            return null;
        }

        return new float[]{worldX, worldY};
    }

    public static float[] windowToWorld(
            long window,
            int mapW,
            int mapH,
            float camX,
            float camY,
            float zoom,
            double mx,
            double my
    ) {
        double[] fb = windowToFramebuffer(window, mx, my);
        return framebufferToWorld(
                fb[0], fb[1],
                mapW, mapH,
                camX, camY, zoom
        );
    }
}