// file: src/main/java/fr/example/map/models/RailInstance.java
package fr.example.map.models;

public final class RailInstance {

    private final float startX;
    private final float startY;
    private final float startZ;

    private final float endX;
    private final float endY;
    private final float endZ;

    private final float centerX;
    private final float centerY;
    private final float centerZ;

    /**
     * Rotation horizontale dans le plan carte.
     */
    private final float yawDeg;

    /**
     * Rotation de pente du segment.
     */
    private final float pitchDeg;

    private final float length2D;
    private final float length3D;

    /**
     * Échelles séparées :
     * - X/Y/Z selon l’axe longitudinal choisi
     */
    private final float scaleX;
    private final float scaleY;
    private final float scaleZ;

    // =========================================================
    // FACTORY (IMPORTANT)
    // =========================================================

    public static RailInstance create(
            float startX, float startY, float startZ,
            float endX, float endY, float endZ,
            float modelLength // longueur du mesh Blender (ex: 23f)
    ) {

        float dx = endX - startX;
        float dy = endY - startY;
        float dz = endZ - startZ;

        // =========================
        // CENTRE
        // =========================
        float centerX = (startX + endX) * 0.5f;
        float centerY = (startY + endY) * 0.5f;
        float centerZ = (startZ + endZ) * 0.5f;

        // =========================
        // LONGUEURS
        // =========================
        float length2D = (float) Math.sqrt(dx * dx + dy * dy);
        float length3D = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);

        // =========================
        // YAW (plan XY)
        // =========================
        float yawDeg = (float) Math.toDegrees(Math.atan2(dy, dx));

        // =========================
        // PITCH (IMPORTANT)
        // =========================
        float pitchDeg = 0f;
        if (length2D > 0.0001f) {
            pitchDeg = (float) Math.toDegrees(Math.atan2(dz, length2D));
        }

        // =========================
        // SCALE (longueur sur X)
        // =========================
        float scaleX = modelLength > 0f ? (length3D / modelLength) : 1f;
        float scaleY = 1f;
        float scaleZ = 1f;

        return new RailInstance(
                startX, startY, startZ,
                endX, endY, endZ,
                centerX, centerY, centerZ,
                yawDeg,
                pitchDeg,
                length2D,
                length3D,
                scaleX,
                scaleY,
                scaleZ
        );
    }

    // =========================================================
    // CONSTRUCTOR
    // =========================================================

    public RailInstance(
            float startX,
            float startY,
            float startZ,
            float endX,
            float endY,
            float endZ,
            float centerX,
            float centerY,
            float centerZ,
            float yawDeg,
            float pitchDeg,
            float length2D,
            float length3D,
            float scaleX,
            float scaleY,
            float scaleZ
    ) {
        this.startX = startX;
        this.startY = startY;
        this.startZ = startZ;
        this.endX = endX;
        this.endY = endY;
        this.endZ = endZ;
        this.centerX = centerX;
        this.centerY = centerY;
        this.centerZ = centerZ;
        this.yawDeg = yawDeg;
        this.pitchDeg = pitchDeg;
        this.length2D = length2D;
        this.length3D = length3D;
        this.scaleX = scaleX;
        this.scaleY = scaleY;
        this.scaleZ = scaleZ;
    }

    // =========================================================
    // GETTERS
    // =========================================================

    public float getStartX() { return startX; }
    public float getStartY() { return startY; }
    public float getStartZ() { return startZ; }

    public float getEndX() { return endX; }
    public float getEndY() { return endY; }
    public float getEndZ() { return endZ; }

    public float getCenterX() { return centerX; }
    public float getCenterY() { return centerY; }
    public float getCenterZ() { return centerZ; }

    public float getYawDeg() { return yawDeg; }
    public float getPitchDeg() { return pitchDeg; }

    public float getLength2D() { return length2D; }
    public float getLength3D() { return length3D; }

    public float getScaleX() { return scaleX; }
    public float getScaleY() { return scaleY; }
    public float getScaleZ() { return scaleZ; }
}