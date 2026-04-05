package fr.example.army.input;

import fr.example.army.Division;
import fr.example.army.ui.ArmyUIController;

import java.util.List;

public class ArmyInputController {

    private final List<Division> divisions;

    public ArmyInputController(List<Division> divisions) {
        this.divisions = divisions;
    }

    /**
     * Appelé depuis MapPanel lors d’un clic gauche
     */
    public void onCantonClicked(int cantonId) {

        for (Division d : divisions) {
            if (d.getCurrentCanton() == cantonId) {

                ArmyUIController.selectDivision(d);
                System.out.println(
                        "[ARMY] Selected division: " + d.getId()
                );
                return;
            }
        }
    }
}
