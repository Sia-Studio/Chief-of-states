// file: src/main/java/fr/example/map/vector/VectorShape.java
package fr.example.map.vector;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Shape vectorielle simple :
 * - 1 contour externe
 * - 0..n trous
 *
 * V1 :
 * - outer = plus grande boucle
 * - holes = autres boucles
 */
public final class VectorShape implements Serializable {

    private static final long serialVersionUID = 1L;

    private VectorPolyline outer;
    private final List<VectorPolyline> holes = new ArrayList<>();

    private int minX = Integer.MAX_VALUE;
    private int minY = Integer.MAX_VALUE;
    private int maxX = Integer.MIN_VALUE;
    private int maxY = Integer.MIN_VALUE;

    public VectorPolyline getOuter() {
        return outer;
    }

    public void setOuter(VectorPolyline outer) {
        this.outer = outer;
        recomputeBounds();
    }

    public List<VectorPolyline> getHoles() {
        return Collections.unmodifiableList(holes);
    }

    public void addHole(VectorPolyline hole) {
        if (hole == null) return;
        holes.add(hole);
        expandBounds(hole);
    }

    public boolean isValid() {
        return outer != null && outer.size() >= 4;
    }

    public int getMinX() { return minX == Integer.MAX_VALUE ? 0 : minX; }
    public int getMinY() { return minY == Integer.MAX_VALUE ? 0 : minY; }
    public int getMaxX() { return maxX == Integer.MIN_VALUE ? 0 : maxX; }
    public int getMaxY() { return maxY == Integer.MIN_VALUE ? 0 : maxY; }

    public int getCenterX() {
        return (getMinX() + getMaxX()) / 2;
    }

    public int getCenterY() {
        return (getMinY() + getMaxY()) / 2;
    }

    private void recomputeBounds() {
        minX = Integer.MAX_VALUE;
        minY = Integer.MAX_VALUE;
        maxX = Integer.MIN_VALUE;
        maxY = Integer.MIN_VALUE;

        if (outer != null) expandBounds(outer);
        for (VectorPolyline h : holes) expandBounds(h);
    }

    private void expandBounds(VectorPolyline pl) {
        if (pl == null || pl.size() <= 0) return;

        minX = Math.min(minX, pl.minX());
        minY = Math.min(minY, pl.minY());
        maxX = Math.max(maxX, pl.maxX());
        maxY = Math.max(maxY, pl.maxY());
    }
}