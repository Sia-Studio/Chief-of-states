// file: src/main/java/fr/example/map/vector/VectorBorderMeshBuilder.java
package fr.example.map.vector;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Convertit les shapes vectorielles en segments GL_LINES.
 *
 * V1 perf :
 * - 1 polyline => segments [p0-p1], [p1-p2], ...
 * - si closed => ajoute [plast-p0]
 *
 * + support offsets multipass pour les frontières d'états
 */
public final class VectorBorderMeshBuilder {

    public float[] buildCantonLines(VectorShapeRegistry registry) {
        if (registry == null || registry.getCantonShapes().isEmpty()) {
            return new float[0];
        }

        List<Float> out = new ArrayList<>(4096);

        for (VectorShape s : registry.getCantonShapes().values()) {
            appendShape(out, s, 0f, 0f);
        }

        return toArray(out);
    }

    public float[] buildStateLinesCore(VectorShapeRegistry registry) {
        if (registry == null || registry.getAllStateShapes().isEmpty()) {
            return new float[0];
        }

        List<Float> out = new ArrayList<>(8192);

        for (Map.Entry<String, List<VectorShape>> e : registry.getAllStateShapes().entrySet()) {
            List<VectorShape> shapes = e.getValue();
            if (shapes == null) continue;

            for (VectorShape s : shapes) {
                appendShape(out, s, 0f, 0f);
            }
        }

        return toArray(out);
    }

    public float[] buildStateLinesExpanded(VectorShapeRegistry registry, float offset) {
        if (registry == null || registry.getAllStateShapes().isEmpty() || offset <= 0f) {
            return new float[0];
        }

        List<Float> out = new ArrayList<>(32768);

        for (Map.Entry<String, List<VectorShape>> e : registry.getAllStateShapes().entrySet()) {
            List<VectorShape> shapes = e.getValue();
            if (shapes == null) continue;

            for (VectorShape s : shapes) {
                appendShape(out, s, -offset,  0f);
                appendShape(out, s,  offset,  0f);
                appendShape(out, s,  0f, -offset);
                appendShape(out, s,  0f,  offset);

                appendShape(out, s, -offset, -offset);
                appendShape(out, s, -offset,  offset);
                appendShape(out, s,  offset, -offset);
                appendShape(out, s,  offset,  offset);
            }
        }

        return toArray(out);
    }

    private void appendShape(List<Float> out, VectorShape shape, float ox, float oy) {
        if (shape == null || !shape.isValid()) return;

        appendPolyline(out, shape.getOuter(), ox, oy);

        for (VectorPolyline hole : shape.getHoles()) {
            appendPolyline(out, hole, ox, oy);
        }
    }

    private void appendPolyline(List<Float> out, VectorPolyline pl, float ox, float oy) {
        if (pl == null || pl.size() < 2) return;

        List<int[]> pts = pl.getPoints();
        if (pts == null || pts.size() < 2) return;

        for (int i = 0; i < pts.size() - 1; i++) {
            int[] a = pts.get(i);
            int[] b = pts.get(i + 1);

            if (a == null || b == null || a.length < 2 || b.length < 2) continue;

            out.add(a[0] + ox);
            out.add(a[1] + oy);
            out.add(b[0] + ox);
            out.add(b[1] + oy);
        }

        if (pl.isClosed()) {
            int[] a = pts.get(pts.size() - 1);
            int[] b = pts.get(0);

            if (a != null && b != null && a.length >= 2 && b.length >= 2) {
                out.add(a[0] + ox);
                out.add(a[1] + oy);
                out.add(b[0] + ox);
                out.add(b[1] + oy);
            }
        }
    }

    private float[] toArray(List<Float> src) {
        float[] out = new float[src.size()];
        for (int i = 0; i < src.size(); i++) {
            out[i] = src.get(i);
        }
        return out;
    }
}