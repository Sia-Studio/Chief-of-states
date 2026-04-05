package fr.example.gui;

import fr.example.map.country.selection.CountrySelectionController;
import fr.example.map.country.CountryData;

import java.util.Map;

public final class GuiDebug {

    private GuiDebug() {}

    public static void logDiplomacyContext() {

        System.out.println("========== GUI DEBUG : diplomacy ==========");

        // =========================
        // COUNTRY SELECTION
        // =========================
        CountryData selected =
                CountrySelectionController.getSelected();

        if (selected == null) {
            System.out.println("[GUI][CTX] Selected country : NONE");
        } else {
            System.out.println(
                    "[GUI][CTX] Selected country : "
                            + selected.getId()
                            + " | name=" + selected.getName()
            );
        }

        // =========================
        // GUI CONTEXT VALUES
        // =========================
        if (GuiContextValuesSnapshot.isEmpty()) {
            System.out.println("[GUI][CTX] GuiContext.values : EMPTY");
        } else {
            System.out.println("[GUI][CTX] GuiContext.values :");
            for (Map.Entry<String, String> e :
                    GuiContextValuesSnapshot.snapshot().entrySet()) {

                System.out.println(
                        "  @" + e.getKey() + " = " + e.getValue()
                );
            }
        }

        // =========================
        // SANITY CHECK
        // =========================
        check("country_name");
        check("country_flag");
        check("country_flag_path");

        System.out.println("==========================================");
    }

    private static void check(String key) {
        String raw = "@" + key;
        String resolved = GuiContext.resolve(raw);

        if (resolved == null || resolved.contains("@")) {
            System.err.println(
                    "[GUI][WARN] @" + key + " NOT RESOLVED"
            );
        } else {
            System.out.println(
                    "[GUI][OK] @" + key + " -> " + resolved
            );
        }
    }
}
