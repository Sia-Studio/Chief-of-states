// file: src/main/java/fr/example/map/vector/VectorEdge.java
package fr.example.map.vector;

/**
 * Edge orienté sur grille.
 *
 * Convention V1 :
 * - les edges sont orientés pour suivre le contour
 * - coordonnées en "grid space" (pixels + bords de pixels)
 */
public record VectorEdge(int x0, int y0, int x1, int y1) {

    public boolean isHorizontal() {
        return y0 == y1;
    }

    public boolean isVertical() {
        return x0 == x1;
    }

    public int dx() {
        return Integer.compare(x1, x0);
    }

    public int dy() {
        return Integer.compare(y1, y0);
    }

    public long startKey() {
        return pack(x0, y0);
    }

    public long endKey() {
        return pack(x1, y1);
    }

    public static long pack(int x, int y) {
        return (((long) x) << 32) ^ (y & 0xffffffffL);
    }
}