// file: src/main/java/fr/example/map/vector/VectorCacheKey.java
package fr.example.map.vector;

import fr.example.map.State;

import java.io.Serializable;
import java.util.*;

public final class VectorCacheKey implements Serializable {

    private static final long serialVersionUID = 1L;

    private final long cantonsBmpLastModified;
    private final long cantonsBmpLength;

    private final long cantonsCsvLastModified;
    private final long cantonsCsvLength;

    private final int rgbMapHash;
    private final int statesHash;

    public VectorCacheKey(
            long cantonsBmpLastModified,
            long cantonsBmpLength,
            long cantonsCsvLastModified,
            long cantonsCsvLength,
            int rgbMapHash,
            int statesHash
    ) {
        this.cantonsBmpLastModified = cantonsBmpLastModified;
        this.cantonsBmpLength = cantonsBmpLength;
        this.cantonsCsvLastModified = cantonsCsvLastModified;
        this.cantonsCsvLength = cantonsCsvLength;
        this.rgbMapHash = rgbMapHash;
        this.statesHash = statesHash;
    }

    public long getCantonsBmpLastModified() {
        return cantonsBmpLastModified;
    }

    public long getCantonsBmpLength() {
        return cantonsBmpLength;
    }

    public long getCantonsCsvLastModified() {
        return cantonsCsvLastModified;
    }

    public long getCantonsCsvLength() {
        return cantonsCsvLength;
    }

    public int getRgbMapHash() {
        return rgbMapHash;
    }

    public int getStatesHash() {
        return statesHash;
    }

    public static int computeRgbMapHash(Map<Integer, Integer> rgbToCantonId) {
        if (rgbToCantonId == null || rgbToCantonId.isEmpty()) return 0;

        List<Map.Entry<Integer, Integer>> entries = new ArrayList<>(rgbToCantonId.entrySet());
        entries.sort(Comparator.comparingInt(Map.Entry::getKey));

        int h = 1;
        for (Map.Entry<Integer, Integer> e : entries) {
            h = 31 * h + Objects.hash(
                    e.getKey(),
                    e.getValue()
            );
        }
        return h;
    }

    public static int computeStatesHash(Map<String, State> states) {
        if (states == null || states.isEmpty()) return 0;

        List<String> ids = new ArrayList<>(states.keySet());
        Collections.sort(ids);

        int h = 1;
        for (String id : ids) {
            State s = states.get(id);
            if (s == null) {
                h = 31 * h;
                continue;
            }

            List<Integer> cantons = new ArrayList<>();
            if (s.getCantons() != null) {
                for (Integer c : s.getCantons()) {
                    if (c != null) cantons.add(c);
                }
            }
            Collections.sort(cantons);

            h = 31 * h + Objects.hash(
                    s.getId(),
                    s.getType(),
                    cantons
            );
        }
        return h;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof VectorCacheKey that)) return false;
        return cantonsBmpLastModified == that.cantonsBmpLastModified
                && cantonsBmpLength == that.cantonsBmpLength
                && cantonsCsvLastModified == that.cantonsCsvLastModified
                && cantonsCsvLength == that.cantonsCsvLength
                && rgbMapHash == that.rgbMapHash
                && statesHash == that.statesHash;
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                cantonsBmpLastModified,
                cantonsBmpLength,
                cantonsCsvLastModified,
                cantonsCsvLength,
                rgbMapHash,
                statesHash
        );
    }

    @Override
    public String toString() {
        return "VectorCacheKey{" +
                "bmpTs=" + cantonsBmpLastModified +
                ", bmpLen=" + cantonsBmpLength +
                ", csvTs=" + cantonsCsvLastModified +
                ", csvLen=" + cantonsCsvLength +
                ", rgbHash=" + rgbMapHash +
                ", statesHash=" + statesHash +
                '}';
    }
}