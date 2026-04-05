// file: src/main/java/fr/example/economy/market/MarketPriceService.java
package fr.example.economy.market;

import fr.example.economy.resource.ResourceDefinition;
import fr.example.economy.resource.ResourceDefinitionLoader;

import java.util.Map;

public final class MarketPriceService {

    // Sensibilité du prix aux tensions (demande - offre)
    private static final double K = 0.35;

    // Clamp multiplicateur
    private static final double MIN_MULT = 0.50;
    private static final double MAX_MULT = 2.50;

    private MarketPriceService() {}

    /** Calcul du prix dynamique une fois par jour (par pays) */
    public static void updateDailyPrices(MarketRuntime mr) {
        if (mr == null) return;

        Map<String, ResourceDefinition> defs = ResourceDefinitionLoader.getAll();
        if (defs == null || defs.isEmpty()) return;

        for (ResourceDefinition def : defs.values()) {
            if (def == null) continue;

            String id = def.getId();
            if (id == null || id.isBlank()) continue;

            double base = Math.max(0.01, (double) def.getCost());

            long supply = mr.getSupply(id);
            long demand = mr.getDemand(id);

            // tension = (demand - supply) / max(1, supply)
            double denom = Math.max(1.0, (double) supply);
            double tension = ((double) demand - (double) supply) / denom;

            double mult = 1.0 + K * tension;
            if (mult < MIN_MULT) mult = MIN_MULT;
            if (mult > MAX_MULT) mult = MAX_MULT;

            mr.setCurrentCost(id, base * mult);
        }
    }
}