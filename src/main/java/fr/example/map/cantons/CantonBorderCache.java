package fr.example.map.cantons;

import java.util.*;

/**
 * CantonBorderCache — données chargées en mémoire depuis cantons_border_cache.bin
 *
 * Contient:
 * - bounds : cantonId -> {minX,minY,maxX,maxY}
 * - fillRuns : cantonId -> runs (y,x0,x1)
 * - borderRuns : cantonId -> runs frontière (y,x0,x1)
 * - neighbors : cantonId -> set cantonId voisins 4-voisins
 */
public final class CantonBorderCache {

    public static final class Run {
        public final int y;
        public final int x0;
        public final int x1;
        public Run(int y, int x0, int x1) {
            this.y = y;
            this.x0 = x0;
            this.x1 = x1;
        }
    }

    public static final class Rect {
        public final int minX, minY, maxX, maxY;
        public Rect(int minX, int minY, int maxX, int maxY) {
            this.minX = minX;
            this.minY = minY;
            this.maxX = maxX;
            this.maxY = maxY;
        }
        public boolean valid() { return minX <= maxX && minY <= maxY; }
        public int w() { return maxX - minX + 1; }
        public int h() { return maxY - minY + 1; }
    }

    private final int width;
    private final int height;
    private final long bmpCrc32;

    private final Map<Integer, Rect> bounds;
    private final Map<Integer, List<Run>> fillRuns;
    private final Map<Integer, List<Run>> borderRuns;
    private final Map<Integer, Set<Integer>> neighbors;

    public CantonBorderCache(
            int width,
            int height,
            long bmpCrc32,
            Map<Integer, Rect> bounds,
            Map<Integer, List<Run>> fillRuns,
            Map<Integer, List<Run>> borderRuns,
            Map<Integer, Set<Integer>> neighbors
    ) {
        this.width = width;
        this.height = height;
        this.bmpCrc32 = bmpCrc32;

        this.bounds = (bounds != null) ? bounds : new HashMap<>();
        this.fillRuns = (fillRuns != null) ? fillRuns : new HashMap<>();
        this.borderRuns = (borderRuns != null) ? borderRuns : new HashMap<>();
        this.neighbors = (neighbors != null) ? neighbors : new HashMap<>();
    }

    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public long getBmpCrc32() { return bmpCrc32; }

    public Map<Integer, Rect> getBounds() { return bounds; }
    public Map<Integer, List<Run>> getFillRuns() { return fillRuns; }
    public Map<Integer, List<Run>> getBorderRuns() { return borderRuns; }
    public Map<Integer, Set<Integer>> getNeighbors() { return neighbors; }

    public List<Run> getFillRuns(int cantonId) {
        List<Run> r = fillRuns.get(cantonId);
        return (r == null) ? Collections.emptyList() : r;
    }

    public Rect getBounds(int cantonId) {
        return bounds.get(cantonId);
    }

    public Set<Integer> getNeighbors(int cantonId) {
        Set<Integer> s = neighbors.get(cantonId);
        return (s == null) ? Collections.emptySet() : s;
    }
}
