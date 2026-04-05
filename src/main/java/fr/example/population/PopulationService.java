// file: src/main/java/fr/example/population/PopulationService.java
package fr.example.population;

import fr.example.map.State;

import java.util.HashMap;
import java.util.Map;

public final class PopulationService {

    private PopulationService() {}

    /**
     * Convertit state.population + state.population_type(%) en nombres absolus.
     *
     * ✅ IMPORTANT (FIX):
     * - On ne lit PLUS des clés FR "retraites/handicapes/..." directement.
     * - On utilise state.getPopulationTypesNormalized() qui:
     *    - canonise FR/EN
     *    - normalise sur 100
     *    - garantit somme == population
     */
    public static PopulationBreakdown compute(State state) {

        PopulationBreakdown out = new PopulationBreakdown();

        if (state == null || state.isOcean()) return out;

        long pop = Math.max(0L, state.getPopulation());
        if (pop <= 0L) return out;

        // ✅ Source unique canonique
        Map<String, Long> abs = state.getPopulationTypesNormalized();
        if (abs == null || abs.isEmpty()) {
            out.set(PopulationActivity.UNEMPLOYED, pop);
            return out;
        }

        long retired   = Math.max(0L, abs.getOrDefault("retired", 0L));
        long disabled  = Math.max(0L, abs.getOrDefault("disabled", 0L));
        long employed  = Math.max(0L, abs.getOrDefault("employed", 0L));
        long unemployed= Math.max(0L, abs.getOrDefault("unemployed", 0L));
        long children  = Math.max(0L, abs.getOrDefault("children", 0L));

        // Sécurité: si jamais ça dérive, on corrige sur unemployed
        long sum = retired + disabled + employed + unemployed + children;
        if (sum != pop) {
            long delta = pop - sum;
            unemployed = Math.max(0L, unemployed + delta);
        }

        out.set(PopulationActivity.RETIRED, retired);
        out.set(PopulationActivity.DISABLED, disabled);
        out.set(PopulationActivity.EMPLOYED, employed);
        out.set(PopulationActivity.UNEMPLOYED, unemployed);
        out.set(PopulationActivity.CHILDREN, children);

        return out;
    }

    /**
     * Applique un breakdown (nombres absolus) -> recalcule un `population_type` en % sur 100.
     * (On garde ton format FR pour les JSON.)
     */
    public static Map<String, Integer> toPercentages(long totalPop, PopulationBreakdown b) {
        Map<String, Integer> out = new HashMap<>();
        if (totalPop <= 0 || b == null) return out;

        long r = b.get(PopulationActivity.RETIRED);
        long h = b.get(PopulationActivity.DISABLED);
        long e = b.get(PopulationActivity.EMPLOYED);
        long u = b.get(PopulationActivity.UNEMPLOYED);
        long c = b.get(PopulationActivity.CHILDREN);

        long sum = Math.max(0L, r + h + e + u + c);
        if (sum <= 0) return out;

        out.put("retraites", (int) Math.round(100.0 * r / sum));
        out.put("handicapes", (int) Math.round(100.0 * h / sum));
        out.put("employes", (int) Math.round(100.0 * e / sum));
        out.put("sans_emploi", (int) Math.round(100.0 * u / sum));
        out.put("enfants", (int) Math.round(100.0 * c / sum));

        return out;
    }
}
