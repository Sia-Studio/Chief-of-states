package fr.example.population;

import java.util.EnumMap;
import java.util.Map;

public final class PopulationBreakdown {

    private final EnumMap<PopulationActivity, Long> counts =
            new EnumMap<>(PopulationActivity.class);

    public PopulationBreakdown() {
        for (PopulationActivity a : PopulationActivity.values()) {
            counts.put(a, 0L);
        }
    }

    public long get(PopulationActivity a) {
        return Math.max(0L, counts.getOrDefault(a, 0L));
    }

    public void set(PopulationActivity a, long v) {
        counts.put(a, Math.max(0L, v));
    }

    public void add(PopulationActivity a, long dv) {
        set(a, get(a) + dv);
    }

    public Map<PopulationActivity, Long> snapshot() {
        return Map.copyOf(counts);
    }

    public long total() {
        long s = 0;
        for (long v : counts.values()) s += Math.max(0L, v);
        return s;
    }
}
