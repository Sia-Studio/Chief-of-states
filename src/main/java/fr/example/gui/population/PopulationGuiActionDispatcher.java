package fr.example.gui.population;

/**
 * PopulationGuiActionDispatcher — COS WM
 *
 * Écran "population" = GUI (pas tab).
 * Rôle : hooks d'ouverture/refresh côté GUI Action Dispatcher.
 *
 * ✅ Aucun dispatch direct dans GuiContext.
 * ✅ Appelle uniquement PopulationGuiController.update().
 */
public final class PopulationGuiActionDispatcher {

    private PopulationGuiActionDispatcher() {}

    /**
     * Appelé quand l'écran population est ouvert (open.population).
     */
    public static void onOpen() {
        PopulationGuiController.update();
    }

    /**
     * Optionnel : si tu routes des actions du style "population.refresh".
     */
    public static void onRefresh() {
        PopulationGuiController.update();
    }
}
