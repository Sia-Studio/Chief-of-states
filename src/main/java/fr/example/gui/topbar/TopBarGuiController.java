// file: src/main/java/fr/example/gui/topbar/TopBarGuiController.java
package fr.example.gui.topbar;

import fr.example.GameContext;
import fr.example.economy.ResourceType;
import fr.example.game.World;
import fr.example.game.country.CountryRuntime;
import fr.example.game.politics.PoliticalStats;
import fr.example.gui.GuiContext;
import fr.example.modifier.ModifierService;

/**
 * Synchronisation World → TopBar GUI.
 * Frame-based, sans logique métier.
 *
 * Source de vérité :
 * - stability / war_support / legitimacy -> PoliticalStats
 * - political_influence / admin_points   -> CountryEconomy
 *
 * ✅ IMPORTANT :
 * Pour éviter tout décalage visuel avec le système des lois,
 * political_influence et admin_points sont lus DIRECTEMENT
 * depuis CountryEconomy, sans modifier d’affichage.
 */
public final class TopBarGuiController {

    private TopBarGuiController() {}

    public static void update() {

        World world = GameContext.getWorld();
        if (world == null) return;

        PoliticalStats stats = world.getPoliticalStats();
        if (stats == null) return;

        CountryRuntime player = GameContext.getPlayerCountryOrNull();

        // =========================
        // Base world stats
        // =========================
        double baseSt = stats.getStability();
        double baseWs = stats.getWarSupport();
        double baseLg = stats.getLegitimacy();

        // =========================
        // Source de vérité des lois
        // =========================
        double baseInf = 0;
        double baseAdm = 0;

        if (player != null && player.getEconomy() != null) {
            baseInf = player.getEconomy().get(ResourceType.POLITICAL_INFLUENCE);
            baseAdm = player.getEconomy().get(ResourceType.ADMIN_POINTS);
        }

        // =========================
        // Modifiers d'affichage
        // =========================
        if (player != null && player.getModifiers() != null) {

            ModifierService ms =
                    new ModifierService(player.getModifiers());

            // ✅ Les % politiques globaux peuvent être modifiés à l’affichage
            baseSt = clampPercent(ms.apply("stability", baseSt));
            baseWs = clampPercent(ms.apply("war_support", baseWs));
            baseLg = clampPercent(ms.apply("legitimacy", baseLg));
        } else {
            baseSt = clampPercent(baseSt);
            baseWs = clampPercent(baseWs);
            baseLg = clampPercent(baseLg);
        }

        // ✅ PI / AP = stock réel économie, sans modifier d’affichage
        baseInf = clampNonNeg(baseInf);
        baseAdm = clampNonNeg(baseAdm);

        // =========================
        // Push GUI
        // =========================
        GuiContext.set("stability", Integer.toString((int) Math.round(baseSt)));
        GuiContext.set("war_support", Integer.toString((int) Math.round(baseWs)));
        GuiContext.set("legitimacy", Integer.toString((int) Math.round(baseLg)));

        GuiContext.set("political_influence", Integer.toString((int) Math.round(baseInf)));
        GuiContext.set("admin_points", Integer.toString((int) Math.round(baseAdm)));
    }

    private static double clampPercent(double v) {
        if (v < 0) return 0;
        if (v > 100) return 100;
        return v;
    }

    private static double clampNonNeg(double v) {
        return Math.max(0, v);
    }
}