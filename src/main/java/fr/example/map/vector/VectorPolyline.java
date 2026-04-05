// file: src/main/java/fr/example/map/vector/VectorPolyline.java
package fr.example.map.vector;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Polyline ordonnée.
 *
 * V1 :
 * - points entiers de grille
 * - closed = true si boucle fermée
 */
public final class VectorPolyline implements Serializable {

    private static final long serialVersionUID = 1L;

    private final List<int[]> points = new ArrayList<>();
    private boolean closed = false;

    public void addPoint(int x, int y) {
        points.add(new int[]{x, y});
    }

    public void addPoint(int[] p) {
        if (p == null || p.length < 2) return;
        addPoint(p[0], p[1]);
    }

    public List<int[]> getPoints() {
        return Collections.unmodifiableList(points);
    }

    public int size() {
        return points.size();
    }

    public boolean isClosed() {
        return closed;
    }

    public void setClosed(boolean closed) {
        this.closed = closed;
    }

    public boolean isValidLoop() {
        return closed && points.size() >= 4;
    }

    public double signedArea() {
        if (points.size() < 3) return 0.0;

        double a = 0.0;
        for (int i = 0; i < points.size(); i++) {
            int[] p0 = points.get(i);
            int[] p1 = points.get((i + 1) % points.size());
            a += ((double) p0[0] * p1[1]) - ((double) p1[0] * p0[1]);
        }
        return a * 0.5;
    }

    public double absArea() {
        return Math.abs(signedArea());
    }

    public int minX() {
        int v = Integer.MAX_VALUE;
        for (int[] p : points) v = Math.min(v, p[0]);
        return v == Integer.MAX_VALUE ? 0 : v;
    }

    public int minY() {
        int v = Integer.MAX_VALUE;
        for (int[] p : points) v = Math.min(v, p[1]);
        return v == Integer.MAX_VALUE ? 0 : v;
    }

    public int maxX() {
        int v = Integer.MIN_VALUE;
        for (int[] p : points) v = Math.max(v, p[0]);
        return v == Integer.MIN_VALUE ? 0 : v;
    }

    public int maxY() {
        int v = Integer.MIN_VALUE;
        for (int[] p : points) v = Math.max(v, p[1]);
        return v == Integer.MIN_VALUE ? 0 : v;
    }
}