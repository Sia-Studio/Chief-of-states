// file: src/main/java/fr/example/economy/production/ProductionService.java
package fr.example.economy.production;

import fr.example.GameContext;
import fr.example.buildings.BuildingDef;
import fr.example.buildings.BuildingService;
import fr.example.economy.CountryEconomy;
import fr.example.economy.market.MarketService;
import fr.example.game.World;
import fr.example.game.country.CountryRuntime;
import fr.example.map.State;
import fr.example.map.cantons.CantonDistributionService;

import java.util.Map;

public final class ProductionService {

    private static final int START_SEED_DAYS = 90;

    private ProductionService() {}

    /**
     * Tick de production "bâtiments" pour un pays (1 jour).
     * ✅ NE tick PAS l'économie ici.
     * @return industryProxy (simple somme des outputs produits aujourd'hui)
     */
    public static long tickDay(CountryRuntime country) {
        if (country == null) return 0L;

        World world = GameContext.getWorldOrNull();
        if (world == null) return 0L;

        CountryEconomy eco = country.getEconomy();
        String countryId = (country.getData() != null) ? country.getData().getId() : null;
        if (countryId == null || countryId.isBlank()) return 0L;

        long industryProxy = 0L;

        for (State state : world.getStates()) {
            if (state == null) continue;
            if (state.isOcean()) continue;

            String owner = state.getOwner();
            if (owner == null || !countryId.equalsIgnoreCase(owner)) continue;

            for (int cantonId : state.getCantons()) {

                Map<String, Long> buildings = CantonDistributionService.getCantonBuildings(cantonId);
                if (buildings == null || buildings.isEmpty()) continue;

                for (var e : buildings.entrySet()) {
                    String buildingId = e.getKey();
                    int level = (int) Math.max(0L, e.getValue() == null ? 0L : e.getValue());
                    if (level <= 0) continue;

                    industryProxy += processBuildingOneDay(country, eco, buildingId, level);
                }
            }
        }

        return industryProxy;
    }

    public static void seedStartingProduction(CountryRuntime country) {
        if (country == null) return;

        World world = GameContext.getWorldOrNull();
        if (world == null) return;

        CountryEconomy eco = country.getEconomy();
        String countryId = (country.getData() != null) ? country.getData().getId() : null;
        if (countryId == null || countryId.isBlank()) return;

        for (State state : world.getStates()) {
            if (state == null) continue;
            if (state.isOcean()) continue;

            String owner = state.getOwner();
            if (owner == null || !countryId.equalsIgnoreCase(owner)) continue;

            for (int cantonId : state.getCantons()) {

                Map<String, Long> buildings = CantonDistributionService.getCantonBuildings(cantonId);
                if (buildings == null || buildings.isEmpty()) continue;

                for (var e : buildings.entrySet()) {
                    String buildingId = e.getKey();
                    int level = (int) Math.max(0L, e.getValue() == null ? 0L : e.getValue());
                    if (level <= 0) continue;

                    seedBuilding(country, eco, buildingId, level, START_SEED_DAYS);
                }
            }
        }

        System.out.println("[PROD][SEED] +" + START_SEED_DAYS + " days for " + countryId);
    }

    /**
     * @return industryProxy gain du bâtiment (somme outputs)
     */
    private static long processBuildingOneDay(CountryRuntime country, CountryEconomy eco, String buildingId, int level) {

        BuildingDef def = BuildingService.getDef(buildingId);
        if (def == null) return 0L;

        Map<String, Integer> inputs = def.getResourceInput();
        if (inputs != null && !inputs.isEmpty()) {
            if (!canSatisfyInputs(eco, inputs, level)) return 0L;
            consumeInputs(eco, inputs, level);
        }

        Map<String, Integer> outputs = def.getResourceOutput();
        if (outputs != null && !outputs.isEmpty()) {
            return addOutputs(country, eco, outputs, level); // proxy = somme outputs
        }

        return 0L;
    }

    private static void seedBuilding(CountryRuntime country, CountryEconomy eco, String buildingId, int level, int days) {

        BuildingDef def = BuildingService.getDef(buildingId);
        if (def == null) return;

        Map<String, Integer> outputs = def.getResourceOutput();
        if (outputs == null || outputs.isEmpty()) return;

        for (var out : outputs.entrySet()) {
            String resId = out.getKey();
            int perLevel = out.getValue() == null ? 0 : out.getValue();
            if (perLevel <= 0) continue;

            long perDay = (long) perLevel * (long) level;
            long total = perDay * (long) days;

            eco.addResource(resId, total);

            // ✅ NEW: enregistre l'offre (supply) générée par le seed
            MarketService.recordSupply(country, resId, total);
        }
    }

    private static boolean canSatisfyInputs(CountryEconomy eco, Map<String, Integer> inputs, int level) {

        for (var in : inputs.entrySet()) {
            String resId = in.getKey();
            int perLevel = in.getValue() == null ? 0 : in.getValue();
            if (perLevel <= 0) continue;

            long need = (long) perLevel * (long) level;
            long have = eco.getResource(resId);

            if (have >= need) continue;

            long missing = need - have;

            boolean bought = fr.example.economy.market.MarketService.tryBuy(eco, resId, missing);
            if (!bought) return false;
        }

        return true;
    }

    private static void consumeInputs(CountryEconomy eco, Map<String, Integer> inputs, int level) {

        for (var in : inputs.entrySet()) {
            String resId = in.getKey();
            int perLevel = in.getValue() == null ? 0 : in.getValue();
            if (perLevel <= 0) continue;

            long need = (long) perLevel * (long) level;
            eco.tryConsumeResource(resId, need);
        }
    }

    /**
     * Ajoute les outputs dans stock string.
     * @return proxy = somme des gains ajoutés
     */
    private static long addOutputs(CountryRuntime country, CountryEconomy eco, Map<String, Integer> outputs, int level) {

        long proxy = 0L;

        for (var out : outputs.entrySet()) {
            String resId = out.getKey();
            int perLevel = out.getValue() == null ? 0 : out.getValue();
            if (perLevel <= 0) continue;

            long gain = (long) perLevel * (long) level;
            eco.addResource(resId, gain);

            // ✅ NEW: enregistre l'offre (supply) produite aujourd'hui
            MarketService.recordSupply(country, resId, gain);

            proxy += gain;
        }

        return proxy;
    }
}