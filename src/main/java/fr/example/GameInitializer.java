package fr.example;

import fr.example.decisions.DecisionService;
import fr.example.decisions.loader.DecisionLoader;

public final class GameInitializer {

    private static boolean initialized = false;

    private GameInitializer() {}

    public static void init() {

        if (initialized) return;
        initialized = true;

        System.out.println("[GAME][INIT] Starting game initialization");

        // =========================
        // PLAYER CONTEXT
        // =========================
        System.out.println(
                "[GAME][INIT] Player = "
                        + GameContext.getPlayerCountry().getName()
        );

        // =========================
        // DATA-DRIVEN SYSTEMS (IN_GAME)
        // =========================
        DecisionLoader.loadAll();
        DecisionService.debugDump();

        System.out.println("[GAME][INIT] Game initialization complete");
    }

    public static boolean isInitialized() {
        return initialized;
    }
}
