// file: src/main/java/fr/example/map/vector/VectorRibbonMeshBuilder.java
package fr.example.map.vector;

import java.util.ArrayList;
import java.util.List;

public final class VectorRibbonMeshBuilder {

    /**
     * Construit un ruban texturé à largeur fixe depuis des polylines.
     *
     * Sortie interleavée :
     * x, y, u, v
     */
    public float[] buildTexturedRibbon(
            List<List<int[]>> polylines,
            float halfWidth,
            float textureRepeatWorld
    ) {
        if (polylines == null || polylines.isEmpty()) {
            return new float[0];
        }

        float hw = Math.max(0.01f, halfWidth);
        float repeat = Math.max(0.01f, textureRepeatWorld);

        List<Float> out = new ArrayList<>(8192);

        for (List<int[]> polyline : polylines) {
            appendPolylineRibbon(out, polyline, hw, repeat);
        }

        float[] arr = new float[out.size()];
        for (int i = 0; i < out.size(); i++) {
            arr[i] = out.get(i);
        }
        return arr;
    }

    private void appendPolylineRibbon(
            List<Float> out,
            List<int[]> polyline,
            float halfWidth,
            float textureRepeatWorld
    ) {
        if (polyline == null || polyline.size() < 2) return;

        float cumulative = 0f;

        for (int i = 0; i < polyline.size() - 1; i++) {
            int[] a = polyline.get(i);
            int[] b = polyline.get(i + 1);

            if (a == null || b == null || a.length < 2 || b.length < 2) continue;

            float ax = a[0];
            float ay = a[1];
            float bx = b[0];
            float by = b[1];

            float dx = bx - ax;
            float dy = by - ay;
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            if (len < 0.001f) continue;

            float nx = -dy / len;
            float ny = dx / len;

            float axL = ax + nx * halfWidth;
            float ayL = ay + ny * halfWidth;
            float axR = ax - nx * halfWidth;
            float ayR = ay - ny * halfWidth;

            float bxL = bx + nx * halfWidth;
            float byL = by + ny * halfWidth;
            float bxR = bx - nx * halfWidth;
            float byR = by - ny * halfWidth;

            float u0 = cumulative / textureRepeatWorld;
            float u1 = (cumulative + len) / textureRepeatWorld;

            // Triangle 1 : A-left, A-right, B-right
            put(out, axL, ayL, u0, 0f);
            put(out, axR, ayR, u0, 1f);
            put(out, bxR, byR, u1, 1f);

            // Triangle 2 : A-left, B-right, B-left
            put(out, axL, ayL, u0, 0f);
            put(out, bxR, byR, u1, 1f);
            put(out, bxL, byL, u1, 0f);

            cumulative += len;
        }
    }

    private void put(List<Float> out, float x, float y, float u, float v) {
        out.add(x);
        out.add(y);
        out.add(u);
        out.add(v);
    }
}