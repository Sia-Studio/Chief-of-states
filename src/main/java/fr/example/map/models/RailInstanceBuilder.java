// file: src/main/java/fr/example/map/models/RailInstanceBuilder.java
package fr.example.map.models;

import java.util.ArrayList;
import java.util.List;

public final class RailInstanceBuilder {

    private RailInstanceBuilder() {}

    /**
     * Taille cible d’un rail (≈ longueur du modèle)
     */
    private static final float TARGET_SEGMENT_LENGTH = 20f;

    public static List<RailInstance> buildSegment(
            float startX, float startY, float startZ,
            float endX, float endY, float endZ,
            float modelLength
    ) {
        List<RailInstance> out = new ArrayList<>();

        float dx = endX - startX;
        float dy = endY - startY;
        float dz = endZ - startZ;

        float length3D = (float) Math.sqrt(dx*dx + dy*dy + dz*dz);

        if (length3D < 0.001f) return out;

        // =========================
        // nombre de subdivisions
        // =========================
        int steps = Math.max(1, (int)(length3D / TARGET_SEGMENT_LENGTH));

        float inv = 1f / steps;

        float prevX = startX;
        float prevY = startY;
        float prevZ = startZ;

        for (int i = 1; i <= steps; i++) {
            float t = i * inv;

            float nx = startX + dx * t;
            float ny = startY + dy * t;
            float nz = startZ + dz * t;

            out.add(RailInstance.create(
                    prevX, prevY, prevZ,
                    nx, ny, nz,
                    modelLength
            ));

            prevX = nx;
            prevY = ny;
            prevZ = nz;
        }

        return out;
    }
}