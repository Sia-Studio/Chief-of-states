package fr.example.map.country.selection;

import fr.example.diplomacy.CountryClickListener;
import fr.example.diplomacy.CountryClickResult;
import fr.example.map.State;
import fr.example.map.country.CountryData;
import fr.example.map.country.CountryService;
import org.lwjgl.glfw.GLFW;

public class MapCountrySelectionListener
        implements CountryClickListener {

    @Override
    public void onCountryClicked(
            CountryClickResult result,
            int button
    ) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) return;
        if (result == null) return;

        State state = result.getState();
        if (state == null) return;

        String ownerId = state.getOwner();
        if (ownerId == null || ownerId.isBlank()) return;

        CountryData country =
                CountryService.getById(ownerId);

        if (country == null) return;

        CountrySelectionController.select(country);
    }
}
