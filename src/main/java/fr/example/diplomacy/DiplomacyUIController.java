// file: src/main/java/fr/example/diplomacy/DiplomacyUIController.java
package fr.example.diplomacy;

import fr.example.GameContext;
import fr.example.gui.GuiContext;
import fr.example.gui.GuiManager;

/**
 * Contrôleur UI diplomatique.
 *
 * ✅ Version stable :
 * - définit la cible
 * - définit diplo_target_country (pour diplo.*)
 * - ouvre diplomacy.gui
 *
 * Le remplissage UI (leaders / donuts / textes) est fait par DiplomacyGuiController.update().
 */
public final class DiplomacyUIController {

    private DiplomacyUIController() {}

    public static void open(String targetCountryId) {

        if (targetCountryId == null || targetCountryId.isBlank()) return;

        String playerId = GameContext.getPlayerCountry().getId();
        if (playerId != null && playerId.equals(targetCountryId)) return;

        DiplomacyContext.setTargetCountry(targetCountryId);
        GuiContext.set("diplo_target_country", targetCountryId);

        // open GUI
        GuiManager.open("diplomacy");
    }

    public static void clear() {
        GuiContext.set("diplo_target_country", "");
        DiplomacyContext.clear();
    }
}
