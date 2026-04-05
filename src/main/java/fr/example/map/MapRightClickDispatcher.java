// file: src/main/java/fr/example/map/MapRightClickDispatcher.java
package fr.example.map;

import fr.example.GameContext;
import fr.example.army.ArmyPathfinder;
import fr.example.army.ArmyService;
import fr.example.army.Division;
import fr.example.diplomacy.DiplomacyUIController;
import fr.example.game.country.CountryRuntime;
import fr.example.gui.GuiContext;
import fr.example.gui.GuiManager;

import java.util.List;

public final class MapRightClickDispatcher {

    private final ArmyService armyService;

    public MapRightClickDispatcher(ArmyService armyService) {
        this.armyService = armyService;
    }

    /**
     * PRIORITÉ :
     * 0) GUI a déjà consommé l'input -> ne rien faire
     * 1) divisions sélectionnées -> ordre de move
     * 2) pays joueur -> player_diplomacy
     * 3) pays étranger -> diplomacy
     *
     * IMPORTANT :
     * Le test "souris sur GUI" doit être fait dans le point d'entrée input
     * (MapInputController / MapPanel), car c'est là qu'on a les vraies coords souris.
     */
    public boolean dispatch(State hoveredState,
                            Integer hoveredCanton,
                            Division selectedDivision) {

        if (GuiContext.isMouseConsumed()) {
            System.out.println("[MAP][RIGHT] blocked: mouse already consumed by GUI");
            return false;
        }

        if (hoveredState == null) {
            return false;
        }

        if (tryMoveSelectedDivisions(hoveredState, hoveredCanton)) {
            return true;
        }

        String targetCountryId = hoveredState.getOwner();
        if (targetCountryId == null || targetCountryId.isBlank()) {
            return false;
        }

        CountryRuntime player = GameContext.getPlayerCountryOrNull();
        String playerCountryId =
                (player != null && player.getData() != null)
                        ? player.getData().getId()
                        : null;

        if (playerCountryId != null && playerCountryId.equals(targetCountryId)) {
            GuiManager.open("player_diplomacy");
            System.out.println("[MAP][RIGHT] opened player_diplomacy for country=" + targetCountryId);
            return true;
        }

        DiplomacyUIController.open(targetCountryId);
        System.out.println("[MAP][RIGHT] opened diplomacy for country=" + targetCountryId);
        return true;
    }

    private boolean tryMoveSelectedDivisions(State hoveredState,
                                             Integer hoveredCanton) {

        if (armyService == null) {
            return false;
        }

        List<Division> selected = armyService.getSelectedDivisions();
        if (selected == null || selected.isEmpty()) {
            return false;
        }

        if (hoveredState == null || hoveredState.isOcean()) {
            System.out.println("[ARMY][MOVE] invalid target state");
            return true;
        }

        if (hoveredCanton == null) {
            System.out.println("[ARMY][MOVE] no target canton");
            return true;
        }

        boolean issuedAtLeastOne = false;

        for (Division division : selected) {
            if (division == null) continue;

            int start = division.getCurrentCanton();
            int goal = hoveredCanton;

            if (start == goal) {
                System.out.println("[ARMY][MOVE] same canton -> ignored division=" + division.getId());
                continue;
            }

            List<Integer> path = ArmyPathfinder.findPath(
                    start,
                    goal,
                    division.getOwner(),
                    armyService.getCantonProvider()
            );

            if (path == null || path.isEmpty()) {
                System.out.println("[ARMY][MOVE] no path division=" + division.getId()
                        + " start=" + start + " goal=" + goal);
                continue;
            }

            armyService.issueMoveOrder(division, path);
            issuedAtLeastOne = true;

            System.out.println("[ARMY][MOVE] order issued"
                    + " division=" + division.getId()
                    + " start=" + start
                    + " goal=" + goal
                    + " path=" + path);
        }

        return true;
    }
}