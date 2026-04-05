// file: src/main/java/fr/example/map/mappanelgroup/MapCamera.java
package fr.example.map.mappanelgroup;

public final class MapCamera {

    private float camX = 0f;
    private float camY = 0f;

    private float rotationZ = 0f;
    private float rotationY = 45f;

    private float distance = 1500f;

    private double lastX;
    private double lastY;
    private boolean dragging = false;

    public static final float ROTATION_SENSITIVITY_Z = 0.2f;
    public static final float ROTATION_SENSITIVITY_Y = 0.2f;

    // 🔥 CONSTANTE DE CONVERSION DISTANCE → ZOOM
    private static final float BASE_DISTANCE = 1500f;

    // =========================
    // GETTERS
    // =========================

    public float getCamX() { return camX; }
    public float getCamY() { return camY; }

    public float getRotationZ() { return rotationZ; }
    public float getRotationY() { return rotationY; }

    public float getDistance() { return distance; }

    // =========================================================
    // 🔥 ZOOM (RESTAURÉ)
    // =========================================================

    /**
     * Zoom logique utilisé par tout le moteur (overlay, UI, etc.)
     * basé sur la distance caméra.
     */
    public float getZoom() {
        return BASE_DISTANCE / distance;
    }

    // =========================
    // CENTER MAP 🔥
    // =========================

    public void centerOnMap(float w, float h) {
        this.camX = w * 0.5f;
        this.camY = h * 0.5f;
    }

    // =========================
    // DRAG
    // =========================

    public void startDrag(double x, double y) {
        dragging = true;
        lastX = x;
        lastY = y;
    }

    public void stopDrag() {
        dragging = false;
    }

    public void drag(double x, double y) {
        if (!dragging) return;

        float dx = (float) (x - lastX);
        float dy = (float) (y - lastY);

        // 🔥 ADAPTATION AU ZOOM
        float zoom = getZoom();

        camX -= dx / zoom;
        camY -= dy / zoom;

        lastX = x;
        lastY = y;
    }

    // =========================
    // ZOOM (SCROLL)
    // =========================

    public void zoomScroll(double offset) {
        distance -= offset * 80f;
        distance = Math.max(200f, Math.min(5000f, distance));
    }

    // =========================
    // ROTATIONS
    // =========================

    public void rotateZ(float dx) {
        rotationZ += dx * ROTATION_SENSITIVITY_Z;
    }

    public void rotateY(float dy) {
        rotationY += dy * ROTATION_SENSITIVITY_Y;
        rotationY = Math.max(10f, Math.min(80f, rotationY));
    }
}