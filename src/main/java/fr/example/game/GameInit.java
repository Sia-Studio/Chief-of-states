// file: src/main/java/fr/example/game/GameInit.java
package fr.example.game;

import fr.example.army.ArmyService;
import fr.example.army.map.ArmyCanton;
import fr.example.army.map.ArmyCantonGraphBuilder;
import fr.example.army.map.ArmyCantonProvider;
import fr.example.decisions.DecisionService;
import fr.example.decisions.loader.DecisionLoader;
import fr.example.events.loader.EventLoader;
import fr.example.laws.national.NationalLawRegistry;
import fr.example.map.ui.CantonCsvLoader;
import fr.example.nationalsituation.NationalSituationRegistry;
import fr.example.parties.PartyLoader;
import fr.example.title.TitleLoader;
import fr.example.title.TitleRegistry;
import fr.example.traits.TraitLoader;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Map;

/**
 * Initialisation globale du jeu.
 *
 * PRINCIPES :
 * - Appelée UNE SEULE FOIS
 * - Ordre strict
 * - Aucun GUI
 * - Aucun GameState
 * - Data-driven only
 */
public final class GameInit {

    private static boolean initialized = false;

    private static ArmyService armyService;

    private GameInit() {}

    // =================================================
    // ENTRY POINT
    // =================================================
    public static void init() throws Exception {

        if (initialized) {
            System.out.println("[GAME INIT] Already initialized — skipping");
            return;
        }

        initialized = true;

        System.out.println("[GAME INIT] ===============================");
        System.out.println("[GAME INIT] Starting initialization");

        initWorldData();
        initArmy();
        initDataDrivenSystems();

        System.out.println("[GAME INIT] Initialization complete");
        System.out.println("[GAME INIT] ===============================");
    }

    // =================================================
    // WORLD / MAP DATA
    // =================================================
    private static void initWorldData() throws Exception {

        System.out.println("[GAME INIT] Loading canton data");

        Map<Integer, Integer> rgbMap =
                CantonCsvLoader.load();

        BufferedImage image = ImageIO.read(
                new File("resources_ldn/map/cantons/cantons.bmp")
        );

        Map<Integer, ArmyCanton> cantons =
                ArmyCantonGraphBuilder.build(image, rgbMap);

        ArmyCantonProvider cantonProvider =
                new ArmyCantonProvider(cantons);

        armyService =
                new ArmyService(cantonProvider);

        System.out.println(
                "[GAME INIT] Cantons loaded: " + cantons.size()
        );
    }

    // =================================================
    // ARMY SYSTEM
    // =================================================
    private static void initArmy() {

        System.out.println("[GAME INIT] Initializing army system");

        armyService.load();

        System.out.println("[GAME INIT] Army system ready");
    }

    // =================================================
    // DATA-DRIVEN SYSTEMS
    // =================================================
    private static void initDataDrivenSystems() {

        System.out.println("[GAME INIT] Loading data-driven systems");

        // =================================================
        // PARTIES POLITIQUES (GLOBAL)
        // =================================================
        PartyLoader.loadAll();

        // ✅ TITLES
        TitleLoader.reload();
        System.out.println("[GAME INIT] Titles loaded: " + TitleRegistry.getAll().size());

        // ✅ TRAITS
        TraitLoader.loadAll();

        // Events
        EventLoader.loadAll();

        fr.example.jobs.JobRegistry.loadAll();

        NationalSituationRegistry.loadAll();

        NationalLawRegistry.loadAll();

        // Decisions
        DecisionLoader.loadAll();

        DecisionService.debugDump();

        System.out.println("[GAME INIT] Data-driven systems loaded");
    }

    // =================================================
    // ACCESSORS
    // =================================================
    public static ArmyService getArmyService() {

        if (!initialized) {
            throw new IllegalStateException(
                    "GameInit not initialized"
            );
        }

        return armyService;
    }
}