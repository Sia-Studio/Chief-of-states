// file: src/main/java/fr/example/gui/politics/PoliticsGuiActionDispatcher.java
package fr.example.gui.politics;

import fr.example.GameContext;
import fr.example.game.country.CountryRuntime;
import fr.example.gui.nationalprojects.NationalProjectsPolicySlotsController;

public final class PoliticsGuiActionDispatcher {

    private PoliticsGuiActionDispatcher() {}

    public static void onOpen() {

        CountryRuntime c = GameContext.getPlayerCountryOrNull();
        if (c == null) return;

        // ton existant
        PoliticalGuiController.update();

        // ✅ NEW: slots projets nationaux dans policy
        NationalProjectsPolicySlotsController.updateForCountry(c);
    }
}