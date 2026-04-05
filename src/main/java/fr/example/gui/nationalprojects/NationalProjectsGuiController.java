// file: src/main/java/fr/example/gui/nationalprojects/NationalProjectsGuiController.java
package fr.example.gui.nationalprojects;

import fr.example.GameContext;
import fr.example.game.country.CountryRuntime;
import fr.example.gui.GuiContext;

public final class NationalProjectsGuiController {

    private static final String DATASET_ID = "national_projects.tree";

    private static String selectedProjectId = null;
    private static NationalProjectsTreeDataset lastDataset;

    private NationalProjectsGuiController() {}

    // =========================================================
    // OPEN
    // =========================================================

    public static void onOpen() {

        if (!GuiContext.has("np.tree.scrollX")) GuiContext.set("np.tree.scrollX", "0");
        if (!GuiContext.has("np.tree.scrollY")) GuiContext.set("np.tree.scrollY", "0");

        rebuild();

        if (selectedProjectId != null) selectProject(selectedProjectId);
        else clearSelectedPanel();
    }

    // =========================================================
    // UPDATE (CALLED EVERY FRAME BY GUI MANAGER)
    // =========================================================

    public static void update() {

        CountryRuntime c = GameContext.getPlayerCountryOrNull();
        if (c == null) return;

        NationalProjectsRuntime rt = c.getNationalProjectsRuntime();
        if (rt == null) return;

        // ✅ rien d’actif → inutile de rebuild
        if (rt.getActiveProjectIdsView().isEmpty()) return;

        // rebuild dataset
        rebuild();

        // refresh panneau sélectionné
        if (selectedProjectId != null) {
            selectProject(selectedProjectId);
        }
    }

    // =========================================================
    // SELECT
    // =========================================================

    public static void selectProject(String projectId) {

        if (projectId == null || projectId.isBlank()) return;

        selectedProjectId = projectId.trim();

        var node = findNode(selectedProjectId);
        if (node == null) {
            clearSelectedPanel();
            return;
        }

        GuiContext.set("np.selected.id", safe(node.id, ""));
        GuiContext.set("np.selected.name",
                (node.name == null || node.name.isBlank()) ? safe(node.id, "") : node.name);

        GuiContext.set("np.selected.icon",
                safe(node.icon, "textures/gui/focus_unknown.png"));

        String status;

        if (node.completed) status = "Terminé";
        else if (node.active) status = "En cours";
        else if (node.available) status = "Disponible";
        else if (node.locked) status = "Verrouillé";
        else status = "Indisponible";

        GuiContext.set("np.selected.status", status);
        GuiContext.set("np.selected.time", buildTimeText(node));

        float p = node.progress;

        if (p <= 0f && node.totalDays > 0 && node.remainingDays >= 0) {

            int done = Math.max(0, node.totalDays - node.remainingDays);
            p = (float) done / (float) node.totalDays;
        }

        if (node.completed) p = 1f;

        if (p < 0f) p = 0f;
        if (p > 1f) p = 1f;

        GuiContext.set("np.selected.progress", String.valueOf(p));

        String pid = safe(node.id, "");
        String act = pid.isEmpty() ? "" : ("np.start." + pid);

        GuiContext.set("np.selected.start_action", act);

        boolean canStart = node.available && !node.active && !node.completed;

        GuiContext.set("np.selected.can_start", canStart ? "1" : "0");
    }

    // =========================================================
    // INTERNALS
    // =========================================================

    private static void rebuild() {

        CountryRuntime c = GameContext.getPlayerCountryOrNull();

        if (c == null) {
            lastDataset = null;
            GuiContext.setDataset(DATASET_ID, null);
            return;
        }

        NationalProjectsTreeDataset ds =
                NationalProjectsService.buildDatasetForCountry(c);

        lastDataset = ds;

        GuiContext.setDataset(DATASET_ID, ds);
        GuiContext.set("np.dataset_id", DATASET_ID);
    }

    private static NationalProjectsTreeDataset.Node findNode(String id) {

        if (lastDataset == null) return null;

        return lastDataset.findNode(id);
    }

    private static String buildTimeText(NationalProjectsTreeDataset.Node n) {

        if (n == null) return "";

        int total = Math.max(0, n.totalDays);
        int rem = Math.max(0, n.remainingDays);

        if (n.completed) return "0 / " + total + " jours";

        if (total <= 0) return n.active ? "En cours" : "";

        int done = Math.max(0, total - rem);

        if (done > total) done = total;

        return done + " / " + total + " jours";
    }

    private static void clearSelectedPanel() {

        GuiContext.set("np.selected.id", "");
        GuiContext.set("np.selected.name", "");
        GuiContext.set("np.selected.icon", "textures/gui/focus_unknown.png");
        GuiContext.set("np.selected.status", "");
        GuiContext.set("np.selected.time", "");
        GuiContext.set("np.selected.progress", "0");
        GuiContext.set("np.selected.start_action", "");
        GuiContext.set("np.selected.can_start", "0");
    }

    private static String safe(String s, String def) {

        if (s == null) return def;

        String t = s.trim();

        return t.isEmpty() ? def : t;
    }
}