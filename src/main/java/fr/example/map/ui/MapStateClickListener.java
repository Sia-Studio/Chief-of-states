package fr.example.map.ui;

import fr.example.diplomacy.CountryClickListener;
import fr.example.diplomacy.CountryClickResult;
import fr.example.gui.GuiManager;
import fr.example.map.State;

/**
 * Listener carte pour la sélection d’un État (territoires).
 */
public class MapStateClickListener
        implements CountryClickListener {

    private final StateSelectionController controller;

    public MapStateClickListener(
            StateSelectionController controller
    ) {
        this.controller = controller;
    }

    @Override
    public void onCountryClicked(
            CountryClickResult result,
            int cantonId
    ) {

        if (result == null) return;

        State state = result.getState();
        if (state == null) return;

        controller.onStateSelected(state);

        // ouverture GUI territoires
        GuiManager.open("territories");

        // cantonId volontairement ignoré pour l’instant
        // (sera utile plus tard pour divisions / bâtiments)
    }
}
