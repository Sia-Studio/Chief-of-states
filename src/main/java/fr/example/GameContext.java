// file: src/main/java/fr/example/GameContext.java
package fr.example;

import fr.example.buildings.BuildingService;
import fr.example.conditions.ConditionContext;
import fr.example.conditions.context.ConditionEvaluator;
import fr.example.game.World;
import fr.example.game.country.CountryRuntime;
import fr.example.time.TimeEngine;

import java.util.HashMap;
import java.util.Map;

public final class GameContext {

    private static World world;
    private static CountryRuntime playerCountry;
    private static TimeEngine timeEngine;

    // =================================================
    // BUILDINGS
    // =================================================
    private static BuildingService buildingService;

    // =================================================
    // ✅ CONDITIONS (GLOBAL SINGLETONS)
    // =================================================
    private static ConditionContext conditionContext;
    private static ConditionEvaluator conditionEvaluator;

    // =================================================
    // 🔥 FLAGS GLOBAUX (DEBUG / EVENTS / EFFETS)
    // =================================================
    private static final Map<String, Boolean> FLAGS = new HashMap<>();

    private GameContext() {}

    // =========================
    // FLAGS API
    // =========================
    public static void setFlag(String id, boolean value) {
        FLAGS.put(id, value);
    }

    public static boolean getFlag(String id) {
        return FLAGS.getOrDefault(id, false);
    }

    public static void clearFlag(String id) {
        FLAGS.remove(id);
    }

    // =========================
    // TIME
    // =========================
    public static void setTimeEngine(TimeEngine engine) {
        timeEngine = engine;
    }

    public static TimeEngine getTimeEngine() {
        return timeEngine;
    }

    // =========================
    // WORLD
    // =========================
    public static void setWorld(World w) {
        if (world != null) {
            throw new IllegalStateException("World already initialized");
        }
        world = w;
    }

    /**
     * 🔒 API STRICTE (quand World est garanti init)
     */
    public static World getWorld() {
        if (world == null) {
            throw new IllegalStateException("World not initialized");
        }
        return world;
    }

    /**
     * ✅ API SAFE (GUI / early init)
     */
    public static World getWorldOrNull() {
        return world;
    }

    public static boolean hasWorld() {
        return world != null;
    }

    // =========================
    // PLAYER COUNTRY
    // =========================
    public static void setPlayerCountry(CountryRuntime country) {
        if (playerCountry != null) {
            throw new IllegalStateException("Player country already set");
        }
        playerCountry = country;
        System.out.println(
                "[GAME][INIT] Player country = "
                        + country.getData().getName()
        );
    }

    public static CountryRuntime getPlayerCountry() {
        if (playerCountry == null) {
            throw new IllegalStateException("Player country not initialized");
        }
        return playerCountry;
    }

    public static CountryRuntime getPlayerCountryOrNull() {
        return playerCountry;
    }

    public static boolean hasPlayerCountry() {
        return playerCountry != null;
    }

    // =========================
    // BUILDINGS SERVICE
    // =========================
    public static void setBuildingService(BuildingService svc) {
        buildingService = svc;
    }

    public static BuildingService getBuildingService() {
        if (buildingService == null) {
            throw new IllegalStateException("BuildingService not initialized");
        }
        return buildingService;
    }

    public static BuildingService getBuildingServiceOrNull() {
        return buildingService;
    }

    // =========================
    // ✅ CONDITIONS API
    // =========================
    public static void setConditionContext(ConditionContext ctx) {
        conditionContext = ctx;
    }

    public static ConditionContext getConditionContext() {
        if (conditionContext == null) {
            throw new IllegalStateException("ConditionContext not initialized");
        }
        return conditionContext;
    }

    public static ConditionContext getConditionContextOrNull() {
        return conditionContext;
    }

    public static void setConditionEvaluator(ConditionEvaluator evaluator) {
        conditionEvaluator = evaluator;
    }

    public static ConditionEvaluator getConditionEvaluator() {
        if (conditionEvaluator == null) {
            throw new IllegalStateException("ConditionEvaluator not initialized");
        }
        return conditionEvaluator;
    }

    public static ConditionEvaluator getConditionEvaluatorOrNull() {
        return conditionEvaluator;
    }
}