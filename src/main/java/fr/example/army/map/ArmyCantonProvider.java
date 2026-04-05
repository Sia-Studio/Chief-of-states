package fr.example.army.map;

import java.util.Map;

public class ArmyCantonProvider {

    private final Map<Integer, ArmyCanton> cantons;

    public ArmyCantonProvider(Map<Integer, ArmyCanton> cantons) {
        this.cantons = cantons;
    }

    public ArmyCanton get(int id) {
        return cantons.get(id);
    }
}
