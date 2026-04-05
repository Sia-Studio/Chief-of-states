// file: src/main/java/fr/example/population/EmploymentBootstrap.java
package fr.example.population;

import fr.example.buildings.BuildingDef;
import fr.example.buildings.BuildingService;
import fr.example.map.State;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * EmploymentBootstrap — COS WM
 *
 * Objectif:
 * - Au démarrage (IN_GAME), les bâtiments déjà présents doivent être "staffés".
 * - Donc: convertir une partie des "unemployed" -> "employed" selon les job slots.
 *
 * IMPORTANT:
 * - State stocke population_type en %.
 * - PopulationService.compute(...) lit ces % (directement ou via normalized).
 * => On DOIT mettre à jour population_type.
 */
public final class EmploymentBootstrap {

    private EmploymentBootstrap() {}

    /**
     * Remplit l'emploi pour les bâtiments déjà présents.
     * @param state State DATA (celui du World, pas une copie)
     */
    public static void ensureFullEmploymentForExistingBuildings(State state) {

        if (state == null || state.isOcean()) return;

        long pop = Math.max(0L, state.getPopulation());
        if (pop <= 0L) return;

        // ✅ slots jobs total (cap à pop "actif" dispo)
        long slots = computeJobSlotsForState(state);
        if (slots <= 0L) return;

        // ─────────────────────────────────────────────
        // Lire breakdown actuel (ABSOLU) depuis % existants
        // ─────────────────────────────────────────────
        Map<String, Long> abs = state.getPopulationTypesNormalized();
        long retired   = abs.getOrDefault("retired", 0L);
        long disabled  = abs.getOrDefault("disabled", 0L);
        long children  = abs.getOrDefault("children", 0L);
        long employed  = abs.getOrDefault("employed", 0L);
        long unemployed= abs.getOrDefault("unemployed", 0L);

        long fixed = retired + disabled + children;
        long activePool = Math.max(0L, pop - fixed);

        // On peut employer au max activePool.
        // On veut "staff" les slots => desired employed = min(slots, activePool)
        long desiredEmployed = Math.min(slots, activePool);

        // Si déjà ok, rien à faire
        if (employed >= desiredEmployed) return;

        // On convertit depuis unemployed en priorité
        long need = desiredEmployed - employed;
        long take = Math.min(need, unemployed);

        employed += take;
        unemployed -= take;

        // Si pas assez de chômeurs (edge), on force quand même la cohérence:
        // employed ne dépasse jamais activePool, unemployed = remainder
        if (employed > activePool) employed = activePool;
        long newUnemployed = Math.max(0L, activePool - employed);

        // ─────────────────────────────────────────────
        // Réécrire population_type en % (somme = 100)
        // ─────────────────────────────────────────────
        writePopulationTypePercents(
                state,
                pop,
                retired,
                disabled,
                children,
                employed,
                newUnemployed
        );

        System.out.println("[EMPLOY][BOOT] " + state.getId()
                + " slots=" + slots
                + " pop=" + pop
                + " employed=" + employed
                + " unemployed=" + newUnemployed);
    }

    // =================================================
    // JOB SLOTS FROM BUILDINGS (state legacy + canton-level aggregation)
    // =================================================
    private static long computeJobSlotsForState(State state) {

        // assure defs chargés
        BuildingService.loadAll();

        Map<String, Long> buildings = safeBuildingsForState(state);
        if (buildings.isEmpty()) return 0L;

        long total = 0L;

        for (Map.Entry<String, Long> e : buildings.entrySet()) {
            String buildingId = e.getKey();
            long level = (e.getValue() == null) ? 0L : Math.max(0L, e.getValue());
            if (buildingId == null || buildingId.isBlank() || level <= 0) continue;

            BuildingDef def = BuildingService.getDef(buildingId);
            if (def == null) continue;

            Map<String, Integer> jobs = def.getJobs();
            if (jobs == null || jobs.isEmpty()) continue;

            for (Map.Entry<String, Integer> je : jobs.entrySet()) {
                int perLevel = (je.getValue() == null) ? 0 : Math.max(0, je.getValue());
                if (perLevel <= 0) continue;

                total += (long) perLevel * level;
            }
        }

        return Math.max(0L, total);
    }

    private static Map<String, Long> safeBuildingsForState(State state) {

        // 1) legacy state-level (si présent)
        try {
            Map<String, Long> m = state.getBuildings();
            if (m != null && !m.isEmpty()) return m;
        } catch (Throwable ignored) {}

        // 2) canton-level aggregation
        try {
            // State.getBuildings() fait déjà aggregate via CantonDistributionService
            // mais si ton impl a un guard "isLoaded()", on tente direct l'aggregate.
            Class<?> cls = Class.forName("fr.example.map.cantons.CantonDistributionService");
            var m = cls.getMethod("aggregateBuildingsForState", State.class);
            Object r = m.invoke(null, state);
            if (r instanceof Map<?, ?> mm) {
                Map<String, Long> out = new HashMap<>();
                for (var e : mm.entrySet()) {
                    Object k = e.getKey();
                    Object v = e.getValue();
                    if (k instanceof String ks) {
                        long lv = (v instanceof Number n) ? n.longValue() : 0L;
                        if (lv > 0) out.put(ks, lv);
                    }
                }
                return out;
            }
        } catch (Throwable ignored) {}

        return Map.of();
    }

    // =================================================
    // WRITE % TO STATE.population_type
    // =================================================
    private static void writePopulationTypePercents(
            State state,
            long pop,
            long retired,
            long disabled,
            long children,
            long employed,
            long unemployed
    ) {
        if (pop <= 0L) {
            state.setPopulation_type(new LinkedHashMap<>());
            return;
        }

        // clamp & reconcile
        long sum = retired + disabled + children + employed + unemployed;
        if (sum != pop) {
            // corrige en mettant le delta sur unemployed
            long delta = pop - sum;
            unemployed = Math.max(0L, unemployed + delta);
        }

        // percents arrondis
        int pRet = pct(retired, pop);
        int pDis = pct(disabled, pop);
        int pChi = pct(children, pop);
        int pEmp = pct(employed, pop);

        int used = pRet + pDis + pChi + pEmp;
        int pUn = 100 - used;
        if (pUn < 0) pUn = 0;

        // ✅ canon keys (ton State canonise FR/EN au read)
        Map<String, Integer> perc = new LinkedHashMap<>();
        perc.put("retired", pRet);
        perc.put("disabled", pDis);
        perc.put("children", pChi);
        perc.put("employed", pEmp);
        perc.put("unemployed", pUn);

        state.setPopulation_type(perc);
    }

    private static int pct(long part, long total) {
        if (total <= 0L) return 0;
        double r = (double) part / (double) total;
        int p = (int) Math.round(r * 100.0);
        if (p < 0) p = 0;
        if (p > 100) p = 100;
        return p;
    }
}
