package fr.example.diplomacy;

import fr.example.GameState;
import fr.example.GameStateManager;
import fr.example.map.State;

/**
 * Contrôleur d'entrée diplomatique.
 *
 * NOTE :
 * - le clic droit carte "standard" est désormais dispatché par MapPanel
 *   via MapRightClickDispatcher.
 * - cette classe peut rester pour d'autres chemins legacy/listeners,
 *   mais ce n'est plus le point de vérité du clic droit map.
 */
public class DiplomacyInputController
        implements CountryClickListener {

    @Override
    public void onCountryClicked(
            CountryClickResult result,
            int mouseButton
    ) {
        if (!GameStateManager.is(GameState.IN_GAME)) {
            return;
        }

        if (result == null) return;

        State state = result.getState();
        if (state == null) return;

        String targetCountryId = result.getCountryId();
        if (targetCountryId == null || targetCountryId.isBlank()) {
            return;
        }

        DiplomacyUIController.open(targetCountryId);

        System.out.println(
                "[DIPLOMACY] UI opened for country=" +
                        targetCountryId
        );
    }
}