// file: src/main/java/fr/example/gui/nationalprojects/NationalProjectsService.java
package fr.example.gui.nationalprojects;

import fr.example.GameContext;
import fr.example.game.country.CountryRuntime;

/**
 * NationalProjectsService — COS WM
 *
 * RÈGLE:
 * - Le runtime est la source unique de vérité pour les hooks
 * - selected_project est exécuté dans NationalProjectsRuntime.start(...)
 * - complete_project est exécuté dans NationalProjectsRuntime.completeNow(...)
 */
public final class NationalProjectsService {

    private NationalProjectsService() {}

    // =========================================================
    // DATASET
    // =========================================================

    public static NationalProjectsTreeDataset buildDatasetForCountry(CountryRuntime c) {

        String cid = (c == null || c.getData() == null) ? "null" : c.getData().getId();
        System.out.println("[NPROJECTS][SERVICE] buildDatasetForCountry country=" + cid);

        NationalProjectsLoader.loadAllIfNeeded();

        NationalProjectsTreeDataset ds =
                NationalProjectsTreeDatasetBuilder.buildDatasetForCountry(c);

        System.out.println("[NPROJECTS][SERVICE] buildDataset OK nodes=" + ds.nodes.size()
                + " edges=" + ds.edges.size()
                + " content=(" + ds.contentWidth + "," + ds.contentHeight + ")");

        return ds;
    }

    // =========================================================
    // START PROJECT
    // =========================================================

    public static boolean startProject(CountryRuntime c, String id) {

        if (c == null || c.getData() == null) {
            System.out.println("[NPROJECTS][SERVICE] startProject FAIL country=null id=" + id);
            return false;
        }
        if (id == null || id.isBlank()) {
            System.out.println("[NPROJECTS][SERVICE] startProject FAIL blank id");
            return false;
        }

        String cid = c.getData().getId();
        String projId = id.trim();

        System.out.println("[NPROJECTS][SERVICE] startProject request country=" + cid + " id=" + projId);

        try {
            NationalProjectsRuntime rt = c.getNationalProjectsRuntime();
            if (rt == null) {
                System.out.println("[NPROJECTS][SERVICE] startProject FAIL runtime=null");
                return false;
            }

            boolean ok = rt.start(c, projId);

            System.out.println("[NPROJECTS][SERVICE] startProject runtime ok=" + ok
                    + " rt=" + rt.getClass().getSimpleName());

            return ok;

        } catch (Throwable t) {
            System.out.println("[NPROJECTS][SERVICE] startProject ERROR: "
                    + t.getClass().getSimpleName() + " " + t.getMessage());
            t.printStackTrace();
            return false;
        }
    }

    // =========================================================
    // PLAYER HELPERS
    // =========================================================

    public static boolean startProjectSafeForPlayer(String projectId) {
        return startProjectForPlayer(projectId);
    }

    public static boolean startProjectForPlayer(String projectId) {
        CountryRuntime c = GameContext.getPlayerCountryOrNull();
        return startProject(c, projectId);
    }
}