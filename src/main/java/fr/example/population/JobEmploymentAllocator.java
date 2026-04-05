// file: src/main/java/fr/example/population/JobEmploymentAllocator.java
package fr.example.population;

import fr.example.GameContext;
import fr.example.buildings.BuildingDef;
import fr.example.buildings.BuildingService;
import fr.example.game.country.CountryRuntime;
import fr.example.map.State;

import java.util.*;

public final class JobEmploymentAllocator {

    private JobEmploymentAllocator() {}

    public static final class JobCounts {
        public final String jobId;
        public final long slots;
        public final long filled;

        public JobCounts(String jobId, long slots, long filled) {
            this.jobId = jobId;
            this.slots = Math.max(0, slots);
            this.filled = Math.max(0, filled);
        }
    }

    public static List<JobCounts> computeCountryJobs(StateProvider statesProvider) {

        if (statesProvider == null) return List.of();

        CountryRuntime c = GameContext.getPlayerCountryOrNull();
        if (c == null || c.getData() == null) return List.of();

        String countryId = c.getData().getId();
        if (countryId == null || countryId.isBlank()) return List.of();

        Collection<State> states = statesProvider.getAllStates();
        if (states == null || states.isEmpty()) return List.of();

        BuildingService.loadAll();

        // 1) slots par job
        Map<String, Long> slots = new LinkedHashMap<>();
        long sumSlots = 0L;

        for (State s : states) {
            if (s == null || s.isOcean()) continue;
            if (!countryId.equalsIgnoreCase(s.getOwner())) continue;

            Map<String, Long> buildings = s.getBuildings(); // ✅ agrège canton-level si CantonDistributionService loaded
            if (buildings == null || buildings.isEmpty()) continue;

            for (Map.Entry<String, Long> e : buildings.entrySet()) {
                String buildingId = e.getKey();
                long level = (e.getValue() == null) ? 0L : Math.max(0L, e.getValue());
                if (buildingId == null || buildingId.isBlank() || level <= 0) continue;

                BuildingDef def = BuildingService.getDef(buildingId);
                if (def == null) continue;

                Map<String, Integer> jobs = def.getJobs();
                if (jobs == null || jobs.isEmpty()) continue;

                for (Map.Entry<String, Integer> je : jobs.entrySet()) {
                    String jobId = je.getKey();
                    int perLevel = (je.getValue() == null) ? 0 : Math.max(0, je.getValue());
                    if (jobId == null || jobId.isBlank() || perLevel <= 0) continue;

                    long add = (long) perLevel * level;
                    slots.put(jobId, slots.getOrDefault(jobId, 0L) + add);
                    sumSlots += add;
                }
            }
        }

        // 2) total employed du pays (via PopulationService)
        long totalEmployed = 0L;
        for (State s : states) {
            if (s == null || s.isOcean()) continue;
            if (!countryId.equalsIgnoreCase(s.getOwner())) continue;

            PopulationBreakdown b = PopulationService.compute(s);
            totalEmployed += b.get(PopulationActivity.EMPLOYED);
        }

        if (sumSlots <= 0L) return toList(slots, Collections.emptyMap());

        long filledTotal = Math.min(totalEmployed, sumSlots);

        // 3) distribution proportionnelle
        Map<String, Long> filled = new LinkedHashMap<>();
        long used = 0L;

        for (Map.Entry<String, Long> e : slots.entrySet()) {
            String jobId = e.getKey();
            long s = e.getValue();

            long f = (s <= 0) ? 0L : Math.round((filledTotal * (double) s) / (double) sumSlots);
            if (f > s) f = s;

            filled.put(jobId, f);
            used += f;
        }

        // 4) correction arrondi
        long delta = filledTotal - used;
        if (delta != 0) {
            List<String> keys = new ArrayList<>(slots.keySet());
            int guard = 0;

            while (delta != 0 && guard++ < 100000) {
                boolean changed = false;

                for (String k : keys) {
                    long s = slots.getOrDefault(k, 0L);
                    long f = filled.getOrDefault(k, 0L);

                    if (delta > 0) {
                        if (f < s) { filled.put(k, f + 1); delta--; changed = true; }
                    } else {
                        if (f > 0) { filled.put(k, f - 1); delta++; changed = true; }
                    }

                    if (delta == 0) break;
                }

                if (!changed) break;
            }
        }

        return toList(slots, filled);
    }

    private static List<JobCounts> toList(Map<String, Long> slots, Map<String, Long> filled) {
        List<JobCounts> out = new ArrayList<>();
        for (Map.Entry<String, Long> e : slots.entrySet()) {
            String jobId = e.getKey();
            out.add(new JobCounts(
                    jobId,
                    e.getValue(),
                    filled.getOrDefault(jobId, 0L)
            ));
        }
        return out;
    }
}
