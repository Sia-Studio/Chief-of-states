// file: src/main/java/fr/example/gui/nationalprojects/NationalProjectsGuiActionDispatcher.java
package fr.example.gui.nationalprojects;

import fr.example.GameContext;
import fr.example.game.country.CountryRuntime;
import fr.example.gui.GuiContext;
import fr.example.gui.GuiManager;
import fr.example.gui.GuiPopupManager;

public final class NationalProjectsGuiActionDispatcher {

    private NationalProjectsGuiActionDispatcher() {}

    /**
     * Actions attendues :
     * - "np.select.<projectId>"
     * - "np.start.<projectId>"
     * - "np.complete.<projectId>"
     * - "np.popup.close"
     * - "np.start_selected"
     *
     * RÈGLE IMPORTANTE :
     * - la fermeture de popup NP lors du complete est gérée par
     *   NationalProjectsRuntime.completeManually(...)
     * - ici on ne doit PAS fermer aveuglément le top popup après complete,
     *   sinon on ferme l'event popup qui vient d'être ouvert
     */
    public static void handle(String action) {
        if (action == null || action.isBlank()) return;

        String a = action.trim();

        if ("np.popup.close".equals(a)) {
            closeOnlyNationalProjectPopupIfPresent();
            return;
        }

        if (a.startsWith("np.select.")) {
            String id = a.substring("np.select.".length()).trim();
            if (!id.isEmpty()) {
                NationalProjectsGuiController.selectProject(id);
            }
            return;
        }

        if (a.startsWith("np.start.")) {
            String id = a.substring("np.start.".length()).trim();
            if (!id.isEmpty()) {
                startAndReturnToPolicy(id);
            }
            return;
        }

        if (a.startsWith("np.complete.")) {
            String id = a.substring("np.complete.".length()).trim();
            if (!id.isEmpty()) {
                completeAndRefreshSafely(id);
            }
            return;
        }

        if ("np.start_selected".equals(a) || "np.start".equals(a)) {
            String id = GuiContext.get("np.selected.id");
            if (id != null && !id.isBlank()) {
                startAndReturnToPolicy(id.trim());
            }
        }
    }

    private static void startAndReturnToPolicy(String projectId) {

        CountryRuntime c = GameContext.getPlayerCountryOrNull();
        if (c == null) return;

        boolean ok = startProjectPreferRuntime(c, projectId);

        System.out.println("[NPROJECTS][UI] start " + projectId + " -> " + ok);

        if (!ok) {
            GuiContext.set("np.error", "Impossible de lancer ce projet.");
            return;
        }

        GuiManager.open("policy");

        try {
            NationalProjectsPolicyController.updateForPlayerCountry();
        } catch (Throwable t) {
            System.err.println("[NPROJECTS][UI] policy refresh failed: " + t);
        }

        GuiContext.set("np.selected.id", "");
    }

    /**
     * IMPORTANT:
     * - completeManually(...) ferme déjà la popup NP si nécessaire
     * - complete_project peut ouvrir un event popup
     * - donc ici on ne ferme PAS le top popup après complete
     * - on ne rouvre policy que s'il n'y a PAS de popup ouverte
     */
    private static void completeAndRefreshSafely(String projectId) {

        CountryRuntime c = GameContext.getPlayerCountryOrNull();
        if (c == null) return;

        boolean ok = false;

        try {
            NationalProjectsRuntime rt = c.getNationalProjectsRuntime();
            ok = (rt != null) && rt.completeManually(c, projectId);
        } catch (Throwable t) {
            System.err.println("[NPROJECTS][UI] complete failed: " + t);
            t.printStackTrace();
        }

        System.out.println("[NPROJECTS][UI] complete " + projectId + " -> " + ok);

        // ✅ NE PAS fermer le top popup ici.
        // Si un event vient d'être ouvert, ce serait lui qu'on fermerait.

        // ✅ Si un popup est ouvert après complete (par ex. event_popup.*),
        // on le laisse visible et on ne change pas l'écran derrière.
        if (GuiPopupManager.hasPopup()) {
            String topId = GuiPopupManager.getTopPopupId();
            System.out.println("[NPROJECTS][UI] popup remains after complete = " + topId);

            // refresh léger éventuel sans casser l'event popup
            try {
                NationalProjectsPolicyController.updateForPlayerCountry();
            } catch (Throwable t) {
                System.err.println("[NPROJECTS][UI] policy refresh failed (popup open): " + t);
            }
            return;
        }

        // ✅ Aucun popup après complete -> on peut revenir sur policy
        GuiManager.open("policy");
        try {
            NationalProjectsPolicyController.updateForPlayerCountry();
        } catch (Throwable t) {
            System.err.println("[NPROJECTS][UI] policy refresh failed: " + t);
        }
    }

    private static boolean startProjectPreferRuntime(CountryRuntime c, String projectId) {

        try {
            if (c.getNationalProjectsRuntime() != null) {
                return c.getNationalProjectsRuntime().start(c, projectId);
            }
        } catch (Throwable t) {
            System.err.println("[NPROJECTS][UI] runtime start failed: " + t);
        }

        try {
            return NationalProjectsService.startProject(c, projectId);
        } catch (Throwable t) {
            System.err.println("[NPROJECTS][UI] service start failed: " + t);
        }

        return false;
    }

    private static void closeOnlyNationalProjectPopupIfPresent() {
        if (!GuiPopupManager.hasPopup()) return;

        String topId = GuiPopupManager.getTopPopupId();
        if (NationalProjectsCompletionPopup.isCompletionPopup(topId)) {
            GuiPopupManager.closeTopPopup();
        } else {
            System.out.println("[NPROJECTS][UI] np.popup.close ignored, top popup is not NP popup: " + topId);
        }
    }
}