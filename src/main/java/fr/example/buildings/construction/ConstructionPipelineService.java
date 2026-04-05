// file: src/main/java/fr/example/buildings/construction/ConstructionPipelineService.java
package fr.example.buildings.construction;

import fr.example.buildings.BuildingService;
import fr.example.game.country.CountryRuntime;
import fr.example.map.cantons.CantonDistributionService;

import java.util.List;

public final class ConstructionPipelineService {

    private ConstructionPipelineService() {}

    public static void onQueueChanged(CountryRuntime country, int cantonId) {
        if (country == null) return;
        if (cantonId <= 0) return;
        tryStartNextForCanton(country, cantonId);
    }

    public static void tickDay(CountryRuntime country) {
        if (country == null) return;

        ConstructionQueueService.tickDays(country, 1);

        List<ConstructionQueueService.ConstructionOrder> done =
                ConstructionQueueService.consumeDone(country);

        if (done != null && !done.isEmpty()) {
            for (ConstructionQueueService.ConstructionOrder o : done) {
                if (o == null) continue;

                int cantonId = parseIntSafe(o.cantonId, -1);
                String bid = (o.buildingId == null) ? "" : o.buildingId.trim();
                if (cantonId <= 0 || bid.isEmpty()) continue;

                if (!isLinkBuilding(bid)) {
                    CantonDistributionService.addBuildingRuntime(cantonId, bid, 1);
                    System.out.println("[BUILD][COMMIT] +" + bid + " canton=" + cantonId);
                } else {
                    System.out.println("[BUILD][COMMIT] link DONE (missing A->B) bid=" + bid + " canton=" + cantonId);
                }

                tryStartNextForCanton(country, cantonId);
            }
        }

        for (Integer c : ConstructionMode.getQueuedCantonsView()) {
            if (c == null || c <= 0) continue;
            tryStartNextForCanton(country, c);
        }
    }

    // =========================================================
    // INTERNAL
    // =========================================================

    private static void tryStartNextForCanton(CountryRuntime country, int cantonId) {
        if (country == null || cantonId <= 0) return;

        String cantonKey = String.valueOf(cantonId);

        if (ConstructionQueueService.hasOngoing(country, cantonKey)) return;

        String nextBuildingId = ConstructionMode.pollNextBuildingForCanton(cantonId);
        if (nextBuildingId == null || nextBuildingId.isBlank()) return;

        if (!BuildingService.isLoaded()) BuildingService.loadAll();
        if (BuildingService.get(nextBuildingId) == null) {
            System.err.println("[BUILD][PIPE] drop UNKNOWN buildingId=" + nextBuildingId
                    + " canton=" + cantonId + " (source queue/GUI bug)");
            return;
        }

        System.out.println("[BUILD][PIPE] tryStart countryObj=" + System.identityHashCode(country)
                + " countryId=" + (country != null ? country.getId() : "null")
                + " canton=" + cantonId);


        boolean started = ConstructionQueueService.start(country, cantonKey, nextBuildingId);
        if (!started) {
            // start peut échouer si quelqu’un a démarré en parallèle => on remet
            ConstructionMode.queueAdd(cantonId, nextBuildingId, 1);
            System.out.println("[BUILD][PIPE] start FAILED canton=" + cantonId + " building=" + nextBuildingId + " (requeued)");
            return;
        }

        // ✅ PAS de markOverlayDirty ici (sinon full rebuild overlay à chaque clic)
        System.out.println("[BUILD][PIPE] start canton=" + cantonId + " building=" + nextBuildingId);
    }

    private static boolean isLinkBuilding(String buildingId) {
        String id = buildingId == null ? "" : buildingId.trim().toLowerCase();
        return id.equals("highway") || id.equals("railway") || id.equals("subway");
    }

    private static int parseIntSafe(String s, int def) {
        if (s == null) return def;
        try { return Integer.parseInt(s.trim()); }
        catch (Exception ignored) { return def; }
    }
}
