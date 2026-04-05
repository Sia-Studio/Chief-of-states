package fr.example.gui.nationalsituation;

import fr.example.gui.GuiManager;

/**
 * NationalSituationGuiActionDispatcher — COS WM
 *
 * Actions:
 * - open_tab.national_situation
 * - close.tab (si tu veux gérer la fermeture ici, optionnel)
 */
public final class NationalSituationGuiActionDispatcher {

    private NationalSituationGuiActionDispatcher() {}

    public static void handle(String action, String arg) {

        if (action == null || action.isBlank()) return;

        switch (action) {

            // ✅ ouverture + injection
            case "open_tab.national_situation" -> {
                GuiManager.openTab("national_situation");
                NationalSituationGuiController.onOpen();
            }

            // optionnel : si tu routes close.tab ici
            // case "close.tab" -> GuiManager.closeTab();

            default -> {
                // silence (ou log si tu veux)
            }
        }
    }
}
