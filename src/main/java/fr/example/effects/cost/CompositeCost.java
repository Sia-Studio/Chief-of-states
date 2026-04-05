package fr.example.effects.cost;

import fr.example.game.country.CountryRuntime;

import java.util.ArrayList;
import java.util.List;

/**
 * CompositeCost
 *
 * Agrégateur de coûts (political_power, stability, etc.)
 */
public final class CompositeCost implements Cost {

    private final List<Cost> costs = new ArrayList<>();

    // =================================================
    // API EXISTANTE (NE PAS CASSER)
    // =================================================
    public void add(Cost cost) {
        if (cost != null) {
            costs.add(cost);
        }
    }

    // =================================================
    // 🔥 NOUVEAU — API PARSER (key = value)
    // =================================================
    public void add(String key, int value) {

        if (key == null) return;

        // ⚠️ TEMPORAIRE
        // Tant que le vrai CostParser n’est pas branché
        // on accepte le coût mais il n’a aucun effet réel
        costs.add(new Cost() {

            @Override
            public boolean canPay(CountryRuntime country) {
                return true;
            }

            @Override
            public void apply(CountryRuntime country) {
                // noop (placeholder)
            }
        });
    }

    // =================================================
    // Cost
    // =================================================
    @Override
    public boolean canPay(CountryRuntime country) {
        for (Cost c : costs) {
            if (!c.canPay(country)) return false;
        }
        return true;
    }

    @Override
    public void apply(CountryRuntime country) {
        for (Cost c : costs) {
            c.apply(country);
        }
    }

    public boolean isEmpty() {
        return costs.isEmpty();
    }
}
