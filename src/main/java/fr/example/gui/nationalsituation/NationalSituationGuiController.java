package fr.example.gui.nationalsituation;

import fr.example.GameContext;
import fr.example.game.country.CountryRuntime;
import fr.example.gui.GuiContext;
import fr.example.nationalsituation.NationalSituationData;
import fr.example.nationalsituation.NationalSituationModifier;

import java.util.List;

/**
 * NationalSituationGuiController — COS WM
 *
 * Bindings:
 * - national_situation.count
 * - national_situation.<i>.id / name / desc / icon / mods
 *
 * mods = multi-lignes (split "\n" par GuiText)
 */
public final class NationalSituationGuiController {

    private NationalSituationGuiController() {}

    // =================================================
    // COMPAT (alias)
    // =================================================

    /**
     * 🔒 Alias compat : certains appels utilisent encore update()
     */
    public static void update() {
        refresh();
    }

    /**
     * 🔒 Alias compat : certains appels peuvent passer un arg.
     * On l’ignore (pattern ancien).
     */
    public static void update(String ignored) {
        refresh();
    }

    // =================================================
    // OPEN / REFRESH
    // =================================================

    public static void onOpen() {
        refresh();

        GuiContext.set("np.ctrlw_down", "false");
    }

    public static void refresh() {

        CountryRuntime country = GameContext.getPlayerCountryOrNull();
        if (country == null) {
            return;
        }

        List<NationalSituationData> actives =
                country.getNationalSituations().getActiveList();

        // clear old
        GuiContext.clearPrefix("national_situation.");

        GuiContext.set(
                "national_situation.count",
                Integer.toString(actives.size())
        );

        for (int i = 0; i < actives.size(); i++) {

            NationalSituationData d = actives.get(i);
            if (d == null) continue;

            GuiContext.set("national_situation." + i + ".id", safe(d.getId()));
            GuiContext.set("national_situation." + i + ".name", safe(d.getName()));
            GuiContext.set("national_situation." + i + ".desc", safe(d.getDesc()));
            GuiContext.set("national_situation." + i + ".icon", safe(d.getIcon()));

            // ✅ multi-lignes
            GuiContext.set(
                    "national_situation." + i + ".mods",
                    buildModsMultiline(d)
            );
        }
    }

    // =================================================
    // BUILD MODS
    // =================================================

    private static String buildModsMultiline(NationalSituationData data) {

        if (data == null || data.getModifiers() == null || data.getModifiers().isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder();

        for (NationalSituationModifier m : data.getModifiers()) {

            if (m == null) continue;
            if (m.getKey() == null || m.getKey().isBlank()) continue;

            if (sb.length() > 0) sb.append("\n");

            String key = m.getKey();
            float value = m.getValue();
            int days = m.getDays();

            sb.append(key)
                    .append(" ")
                    .append(formatFloat(value))
                    .append(" (")
                    .append(days > 0 ? days : 0)
                    .append("d)");
        }

        return sb.toString();
    }

    private static String formatFloat(float v) {
        // évite -0.15000001
        float r = Math.round(v * 100f) / 100f;

        // proche d’un int => int
        if (Math.abs(r - Math.round(r)) < 0.00001f) {
            return Integer.toString(Math.round(r));
        }

        String s = Float.toString(r);
        if (s.contains(".")) {
            while (s.endsWith("0")) s = s.substring(0, s.length() - 1);
            if (s.endsWith(".")) s = s.substring(0, s.length() - 1);
        }
        return s;
    }

    private static String safe(String s) {
        return (s == null) ? "" : s;
    }
}
