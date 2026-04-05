// file: src/main/java/fr/example/gui/territories/TerritoriesGuiActionDispatcher.java
package fr.example.gui.territories;

import fr.example.territories.TerritoriesService;

/**
 * Actions GUI territories.*
 */
public final class TerritoriesGuiActionDispatcher {

    private TerritoriesGuiActionDispatcher() {}

    public static void handle(String action) {
        if (action == null) return;

        switch (action) {
            case "territories.scroll_up" -> TerritoriesGuiController.scrollUp();
            case "territories.scroll_down" -> TerritoriesGuiController.scrollDown();

            case "territories.clear_selection" -> TerritoriesGuiController.clearSelection();

            case "territories.create_state" -> {
                TerritoriesService.createNewStateFromSelection();
                TerritoriesGuiController.update();
            }

            // ✅ Arm merge mode (ensuite clic droit sur la carte)
            case "territories.merge_selected" -> TerritoriesGuiController.armMergeMode();

            default -> {
                // ignore
            }
        }
    }
}
