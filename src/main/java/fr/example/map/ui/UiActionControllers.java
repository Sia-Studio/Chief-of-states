package fr.example.map.ui;

import fr.example.army.ui.ArmyUIController;
import fr.example.diplomacy.DiplomacyGuiActionDispatcher;

public final class UiActionControllers {

    public static void updateAll() {
        StateOverlayController.update();
        DiplomacyGuiActionDispatcher.update();
        ArmyUIController.update();
        // future: LawsUIController.update();
    }
}

