// file: src/main/java/fr/example/game/state/StateRuntime.java
package fr.example.game.state;

import fr.example.economy.EconomyStock;
import fr.example.economy.ResourceType;
import fr.example.game.country.CountryRuntime;
import fr.example.map.State;

public class StateRuntime {

    private final State data;
    private final CountryRuntime owner;

    // Production brute journalière (legacy)
    private final EconomyStock baseProduction = new EconomyStock();

    public StateRuntime(State data, CountryRuntime owner) {
        this.data = data;
        this.owner = owner;
        initBaseProduction();
    }

    private void initBaseProduction() {
        // Ces valeurs pourront venir du JSON plus tard
        baseProduction.add(ResourceType.INDUSTRY, 2);
        baseProduction.add(ResourceType.MANPOWER, 5);
        baseProduction.add(ResourceType.FOOD, 3);
    }

    public void tickDay() {
        // 🔁 Transfert direct vers l'économie nationale (legacy)
        if (owner != null && owner.getEconomy() != null) {
            owner.getEconomy().addProduction(baseProduction);
        }
    }

    // =================================================
    // ✅ REQUIRED BY ProductionService
    // =================================================
    public State getState() {
        return data;
    }

    // =================================================
    // EXISTING API (keep)
    // =================================================
    public State getData() {
        return data;
    }

    public EconomyStock getBaseProduction() {
        return baseProduction;
    }

    public CountryRuntime getOwner() {
        return owner;
    }
}
