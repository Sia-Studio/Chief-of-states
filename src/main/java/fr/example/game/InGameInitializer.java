// file: src/main/java/fr/example/game/InGameInitializer.java
package fr.example.game;

import fr.example.GameContext;
import fr.example.characters.CharacterAssignmentService;
import fr.example.conditions.ConditionContext;
import fr.example.conditions.context.ConditionEvaluator;
import fr.example.conditions.context.PartyContext;
import fr.example.economy.resource.ResourceDefinitionLoader;
import fr.example.game.country.CountryRuntime;
import fr.example.game.country.CountryRuntimeInitializer;
import fr.example.game.state.StateRuntime;
import fr.example.laws.LawBootstrap;
import fr.example.laws.LawService;
import fr.example.map.State;
import fr.example.map.StateService;

import java.util.Map;

public final class InGameInitializer {

    private InGameInitializer() {}

    public static void init() {

        System.out.println("[GAME] Initializing IN_GAME systems");

        CountryRuntime player =
                GameContext.getPlayerCountryOrNull();

        // =================================================
        // INIT RUNTIMES WORLD
        // =================================================
        GameContext.getWorld().initAllCountryRuntimesIfNeeded();

        // =================================================
        // 🔥 FIX CRITIQUE : SYNC STATE → RUNTIME
        // =================================================
        for (State s : GameContext.getWorld().getStates()) {

            if (s == null) continue;

            String ownerId = s.getOwner();
            if (ownerId == null || ownerId.isBlank()) continue;

            CountryRuntime owner =
                    GameContext.getWorld().getCountry(ownerId);

            if (owner == null) continue;

            boolean found = false;

            for (StateRuntime sr : owner.getStates()) {
                if (sr != null
                        && sr.getState() != null
                        && s.getId().equals(sr.getState().getId())) {
                    found = true;
                    break;
                }
            }

            if (!found) {
                owner.addState(new StateRuntime(s, owner));
                System.out.println("[FIX] created missing StateRuntime for " + s.getId());
            }
        }

        if (player == null) {
            throw new IllegalStateException(
                    "Player country not set before IN_GAME"
            );
        }

        if (player.getSourceJson() == null) {
            throw new IllegalStateException(
                    "Player CountryRuntime has no source JSON"
            );
        }

        // =================================================
        // POLITICS — CRI
        // =================================================
        String pid = player.getId();
        boolean already = (pid != null && CountryRuntimeInitializer.isInitialized(pid));

        if (!already) {
            CharacterAssignmentService.initForCountry(
                    player.getData()
            );

            CountryRuntimeInitializer.initPolitics(
                    player,
                    player.getSourceJson()
            );
        } else {
            try {
                CountryRuntimeInitializer.initPolitics(player, player.getSourceJson());
            } catch (Throwable ignored) {}
        }

        // =================================================
        // EMPLOYMENT
        // =================================================
        fr.example.buildings.BuildingService.loadAll();

        String playerId = player.getId();
        for (State s : GameContext.getWorld().getStates()) {
            if (s == null || s.isOcean()) continue;
            if (playerId == null || playerId.isBlank()) break;
            if (!playerId.equalsIgnoreCase(s.getOwner())) continue;

            fr.example.population.EmploymentBootstrap
                    .ensureFullEmploymentForExistingBuildings(s);
        }

        // =================================================
        // STATES (INIT / FIRST TICK)
        // =================================================
        for (StateRuntime state : player.getStates()) {
            state.tickDay();
        }

        // =================================================
        // 🔥 BUILD STATE INDEX (MAINTENANT FIABLE)
        // =================================================
        StateService.buildIndexFromWorld(
                GameContext.getWorld().getStates()
        );

        System.out.println("[DEBUG] state index size="
                + StateService.getIndexedCount());

        // =================================================
        // LAWS
        // =================================================
        ConditionContext ctx = new ConditionContext();
        ctx.setCountryId(player.getId());

        PartyContext parties = player.getPartyContext();
        ConditionEvaluator evaluator =
                GameContext.getWorld().getConditionEvaluator();

        LawBootstrap.loadAll(
                ctx,
                parties,
                evaluator
        );

        LawService.initForCountry(
                player,
                ctx,
                parties,
                evaluator
        );

        applyStartingLaws(player);

        ResourceDefinitionLoader.loadAllIfNeeded();

        fr.example.economy.production.ProductionService.seedStartingProduction(
                GameContext.getPlayerCountry()
        );

        var te = GameContext.getTimeEngine();
        if (te != null) {
            te.requestImmediateDayTick();
            System.out.println("[GAME][INIT] requested immediate day tick");
        }

        System.out.println(
                "[GAME] IN_GAME ready for " + player.getId()
        );
    }

    private static void applyStartingLaws(CountryRuntime country) {
        if (country == null) return;
        if (country.getData() == null) return;

        Map<String, String> laws = country.getData().getStartingLaws();
        if (laws == null || laws.isEmpty()) {
            System.out.println("[LAWS][INIT] no starting laws for " + country.getId());
            return;
        }

        System.out.println("[LAWS][INIT] applying starting laws for " + country.getId() + " -> " + laws);

        boolean changed = false;

        for (Map.Entry<String, String> e : laws.entrySet()) {
            String slotId = e.getKey();
            String lawId = e.getValue();

            boolean ok = LawService.applyStartingLawById(country, slotId, lawId);

            System.out.println("[LAWS][INIT] "
                    + (ok ? "OK" : "FAIL")
                    + " slot=" + slotId
                    + " law=" + lawId);

            if (ok) {
                changed = true;
            }
        }

        if (changed) {
            CharacterAssignmentService.initForCountry(country);
            System.out.println("[LAWS][INIT] character/institution rebuild done for " + country.getId());
        }
    }
}