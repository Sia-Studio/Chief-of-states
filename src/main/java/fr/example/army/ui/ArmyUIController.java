package fr.example.army.ui;

import fr.example.gui.GuiContext;

public final class ArmyUIController {

    private static ArmyWindow window;

    private ArmyUIController() {}

    public static void init(ArmyWindow armyWindow) {
        window = armyWindow;
    }

    public static void update() {

        if (window == null) return;

        // Bouton topbar
        if ("true".equals(GuiContext.get("open_army"))) {
            GuiContext.set("open_army", "false");
            window.toggle();
        }

        // Onglets (hotkeys UI)
        if ("true".equals(GuiContext.get("army_tab_overview"))) {
            GuiContext.set("army_tab_overview", "false");
            window.setTab(ArmyWindow.Tab.OVERVIEW);
        }

        if ("true".equals(GuiContext.get("army_tab_divisions"))) {
            GuiContext.set("army_tab_divisions", "false");
            window.setTab(ArmyWindow.Tab.DIVISIONS);
        }

        if ("true".equals(GuiContext.get("army_tab_stats"))) {
            GuiContext.set("army_tab_stats", "false");
            window.setTab(ArmyWindow.Tab.STATS);
        }
    }

    public static void render() {
        if (window != null) {
            window.render();
        }
    }

    public static void selectDivision(
            fr.example.army.Division division
    ) {
        if (window != null) {
            window.setSelectedDivision(division);
        }
    }
}
