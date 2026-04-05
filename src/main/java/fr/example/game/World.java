// file: src/main/java/fr/example/game/World.java
package fr.example.game;

import fr.example.army.ArmyService;
import fr.example.conditions.ConditionContext;
import fr.example.conditions.context.ConditionEvaluator;
import fr.example.economy.market.MarketPriceService;
import fr.example.economy.market.MarketRuntime;
import fr.example.economy.market.MarketService;
import fr.example.economy.production.ProductionService;
import fr.example.game.country.CountryRuntime;
import fr.example.game.country.CountryRuntimeInitializer;
import fr.example.game.politics.PoliticalService;
import fr.example.game.politics.PoliticalStats;
import fr.example.map.State;

import java.util.*;

public final class World {

    private final ArmyService armyService;
    private final PoliticalService politicalService;

    private final ConditionContext conditionContext =
            new ConditionContext();

    private final ConditionEvaluator conditionEvaluator =
            new ConditionEvaluator();

    private final Map<String, CountryRuntime> countries =
            new LinkedHashMap<>();

    private Map<String, State> statesMap = Collections.emptyMap();

    private boolean runtimesInitialized = false;

    public World(ArmyService armyService) {
        if (armyService == null) {
            throw new IllegalArgumentException(
                    "ArmyService cannot be null"
            );
        }

        this.armyService = armyService;

        this.politicalService =
                new PoliticalService(new PoliticalStats());
    }

    public void setStatesMap(Map<String, State> states) {
        this.statesMap = (states == null)
                ? Collections.emptyMap()
                : states;
    }

    public Map<String, State> getStatesMap() {
        return (statesMap == null)
                ? Collections.emptyMap()
                : statesMap;
    }

    public Collection<State> getStates() {
        return getStatesMap().values();
    }

    public void addCountry(CountryRuntime country) {
        if (country == null) {
            throw new IllegalArgumentException(
                    "CountryRuntime cannot be null"
            );
        }

        String id = country.getData().getId();

        if (countries.containsKey(id)) {
            throw new IllegalStateException(
                    "Country already registered: " + id
            );
        }

        countries.put(id, country);
    }

    public void injectGovernmentForCountry(CountryRuntime country) {
        if (country == null) return;

        try {
            ConditionContext ctx = getConditionContext();
            ctx.setGovernmentRepresentation(country.getGovernmentRepresentation());
            ctx.setGovernmentExecutive(country.getGovernmentExecutive());
            ctx.setGovernmentSuffrage(country.getGovernmentSuffrage());
            ctx.setGovernmentPartySystem(country.getGovernmentPartySystem());
        } catch (Throwable ignored) {
        }
    }

    public CountryRuntime getCountry(String id) {
        return countries.get(id);
    }

    public Collection<CountryRuntime> getCountries() {
        return Collections.unmodifiableCollection(
                countries.values()
        );
    }

    public ArmyService getArmyService() {
        return armyService;
    }

    public PoliticalService getPoliticalService() {
        return politicalService;
    }

    public PoliticalStats getPoliticalStats() {
        return politicalService.getStats();
    }

    public ConditionContext getConditionContext() {
        return conditionContext;
    }

    public ConditionEvaluator getConditionEvaluator() {
        return conditionEvaluator;
    }

    public void initAllCountryRuntimesIfNeeded() {

        if (runtimesInitialized) return;
        runtimesInitialized = true;

        String playerId = getPlayerIdSafe();

        int ok = 0;

        for (CountryRuntime c : countries.values()) {

            if (c == null || c.getData() == null) continue;

            String id = c.getData().getId();
            if (id == null || id.isBlank()) continue;

            if (playerId != null && playerId.equalsIgnoreCase(id)) {
                if (CountryRuntimeInitializer.isInitialized(id)) {
                    continue;
                }
            }

            try {
                CountryRuntimeInitializer.initForCountry(c);
                ProductionService.seedStartingProduction(c);
                ok++;
            } catch (Throwable t) {
                System.err.println("[WORLD] init runtime failed for "
                        + id + " : " + t);
            }
        }

        System.out.println("[WORLD] initAllCountryRuntimesIfNeeded OK=" + ok
                + " total=" + countries.size());
    }

    private static String getPlayerIdSafe() {
        try {
            Class<?> gc = Class.forName("fr.example.GameContext");

            try {
                var m = gc.getMethod("getPlayerCountryOrNull");
                Object runtime = m.invoke(null);
                if (runtime != null) {
                    try {
                        var mid = runtime.getClass().getMethod("getId");
                        Object id = mid.invoke(runtime);
                        if (id != null) return String.valueOf(id);
                    } catch (Throwable ignored) {}
                }
            } catch (Throwable ignored) {}

            try {
                var m = gc.getMethod("getPlayerCountry");
                Object runtime = m.invoke(null);
                if (runtime != null) {
                    try {
                        var mid = runtime.getClass().getMethod("getId");
                        Object id = mid.invoke(runtime);
                        if (id != null) return String.valueOf(id);
                    } catch (Throwable ignored) {}
                }
            } catch (Throwable ignored) {}

        } catch (Throwable ignored) {}

        return null;
    }

    /**
     * DAILY UPDATE = source unique du tick journalier.
     *
     * IMPORTANT :
     * - le mouvement des divisions n'est PLUS piloté ici
     * - il doit être piloté par le système de temps via
     *   armyService.updateMovementByMinutes(deltaGameMinutes)
     */
    public void update() {

        // tick journalier armée éventuel
        armyService.update();

        politicalService.onNewDay();

        for (CountryRuntime country : countries.values()) {
            if (country == null) continue;

            country.tickDay();

            try {
                MarketRuntime mr = MarketService.getOrCreate(country);
                MarketPriceService.updateDailyPrices(mr);
                mr.resetDailySupplyDemand();
            } catch (Throwable t) {
                System.err.println("[WORLD] market price update failed: " + t);
            }
        }
    }
}