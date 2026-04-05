// file: src/main/java/fr/example/gui/army/ArmyGuiController.java
package fr.example.gui.army;

import fr.example.GameContext;
import fr.example.army.ArmyService;
import fr.example.army.Brigade;
import fr.example.army.Division;
import fr.example.gui.GuiContext;

import java.util.List;

public final class ArmyGuiController {

    private ArmyGuiController() {}

    public static void onOpen() {
        seedDefaults();
        update();
    }

    /**
     * Appelée par GuiManager.update() quand l'écran "army" est ouvert
     * (ou au minimum au onOpen + après une sélection).
     */
    public static void update() {

        seedDefaults();

        ArmyService army = getArmyOrNull();
        if (army == null) {
            GuiContext.set("army.divisions.count", "0");
            clearSelectedPanel();
            GuiContext.set("army.brigades.count", "0");
            return;
        }

        List<Division> divs = army.getDivisions();
        int count = (divs == null ? 0 : divs.size());
        GuiContext.set("army.divisions.count", String.valueOf(count));

        // slots divisions
        for (int i = 0; i < count; i++) {
            Division d = divs.get(i);
            if (d == null) continue;

            String prefix = "army.divisions." + i + ".";

            GuiContext.set(prefix + "id", nz(d.getId()));
            GuiContext.set(prefix + "name", nz(d.getName()));
            GuiContext.set(prefix + "owner", nz(d.getOwner()));
            GuiContext.set(prefix + "canton", String.valueOf(d.getCurrentCanton()));
            GuiContext.set(prefix + "org", String.valueOf(Math.round(d.getOrganization())));
            GuiContext.set(prefix + "strength", String.valueOf(Math.round(d.getStrength())));
            GuiContext.set(prefix + "combat_power", String.valueOf(d.getCombatPower()));

            GuiContext.set(prefix + "composition", formatComposition(d));
            GuiContext.set(prefix + "tooltip", buildTooltip(d));
        }

        // panneau droit + brigades
        updateSelectedPanel(divs);
    }

    // =================================================
    // SELECTION
    // =================================================
    public static void selectIndex(int idx) {
        GuiContext.set("army.selected_index", String.valueOf(idx));
        update();
    }

    private static void updateSelectedPanel(List<Division> divs) {

        int count = (divs == null ? 0 : divs.size());

        int idx = GuiContext.getInt("army.selected_index", -1);
        if (idx < 0 || idx >= count) {
            // auto-select si rien sélectionné
            if (count > 0) {
                idx = 0;
                GuiContext.set("army.selected_index", "0");
            } else {
                clearSelectedPanel();
                GuiContext.set("army.brigades.count", "0");
                return;
            }
        }

        Division d = divs.get(idx);
        if (d == null) {
            clearSelectedPanel();
            GuiContext.set("army.brigades.count", "0");
            return;
        }

        GuiContext.set("army.selected_division_id", nz(d.getId()));

        GuiContext.set("army.selected.id", nz(d.getId()));
        GuiContext.set("army.selected.name", nz(d.getName()));
        GuiContext.set("army.selected.owner", nz(d.getOwner()));
        GuiContext.set("army.selected.canton", String.valueOf(d.getCurrentCanton()));
        GuiContext.set("army.selected.org", String.valueOf(Math.round(d.getOrganization())));
        GuiContext.set("army.selected.str", String.valueOf(Math.round(d.getStrength())));
        GuiContext.set("army.selected.combat_power", String.valueOf(d.getCombatPower()));
        GuiContext.set("army.selected.composition", formatComposition(d));

        // brigades list
        List<Brigade> bs = d.getBrigades();
        int bCount = (bs == null ? 0 : bs.size());
        GuiContext.set("army.brigades.count", String.valueOf(bCount));

        for (int i = 0; i < bCount; i++) {
            Brigade b = bs.get(i);
            if (b == null) continue;

            String p = "army.brigades." + i + ".";
            GuiContext.set(p + "type", b.getType() == null ? "" : b.getType().name());
            GuiContext.set(p + "manpower", String.valueOf(Math.max(0, b.getManpower())));
            GuiContext.set(p + "manpower_max", String.valueOf(Math.max(1, b.getManpowerMax())));
            GuiContext.set(p + "strength_percent", String.valueOf(b.getStrengthPercent()));
            GuiContext.set(p + "combat_power", String.valueOf(b.getCombatPower()));
        }
    }

    private static void clearSelectedPanel() {
        GuiContext.set("army.selected_division_id", "");
        GuiContext.set("army.selected.id", "");
        GuiContext.set("army.selected.name", "No division selected");
        GuiContext.set("army.selected.owner", "");
        GuiContext.set("army.selected.canton", "");
        GuiContext.set("army.selected.org", "0");
        GuiContext.set("army.selected.str", "0");
        GuiContext.set("army.selected.combat_power", "0");
        GuiContext.set("army.selected.composition", "");
    }

    // =================================================
    // DEFAULTS (replaces GuiContext.setIfAbsent)
    // =================================================
    private static void seedDefaults() {
        putIfAbsent("army.divisions.count", "0");
        putIfAbsent("army.divisions.scroll_y", "0");

        putIfAbsent("army.brigades.count", "0");
        putIfAbsent("army.brigades.scroll_y", "0");

        putIfAbsent("army.selected_index", "-1");
        putIfAbsent("army.selected_division_id", "");

        // panneau droit (au cas où)
        putIfAbsent("army.selected.name", "No division selected");
        putIfAbsent("army.selected.owner", "");
        putIfAbsent("army.selected.canton", "");
        putIfAbsent("army.selected.org", "0");
        putIfAbsent("army.selected.str", "0");
    }

    private static void putIfAbsent(String key, String value) {
        String v = GuiContext.get(key);
        if (v == null) GuiContext.set(key, value);
    }

    // =================================================
    // FORMATTERS
    // =================================================
    private static String formatComposition(Division d) {
        List<Brigade> bs = d.getBrigades();
        if (bs == null || bs.isEmpty()) return "";

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < bs.size(); i++) {
            Brigade b = bs.get(i);
            if (b == null || b.getType() == null) continue;

            String type = b.getType().name();
            long mp = Math.max(0, (long) b.getManpower());

            if (sb.length() > 0) sb.append(" | ");
            sb.append(shortType(type)).append(" ").append(mp);
        }
        return sb.toString();
    }

    private static String buildTooltip(Division d) {
        StringBuilder sb = new StringBuilder();

        sb.append(nz(d.getName()));
        sb.append("\nOwner: ").append(nz(d.getOwner()));
        sb.append("\nCanton: ").append(d.getCurrentCanton());
        sb.append("\nORG: ").append(Math.round(d.getOrganization())).append("%");
        sb.append("\nSTR: ").append(Math.round(d.getStrength())).append("%");
        sb.append("\nPower: ").append(d.getCombatPower());

        List<Brigade> bs = d.getBrigades();
        if (bs != null && !bs.isEmpty()) {
            sb.append("\n\nBrigades:");
            for (Brigade b : bs) {
                if (b == null) continue;
                sb.append("\n- ")
                        .append(b.getType() == null ? "" : b.getType().name())
                        .append(" : ")
                        .append(Math.max(0, b.getManpower()))
                        .append("/")
                        .append(Math.max(1, b.getManpowerMax()))
                        .append(" (")
                        .append(b.getStrengthPercent())
                        .append("%)");
            }
        }

        return sb.toString();
    }

    private static String shortType(String type) {
        if (type == null) return "";
        return switch (type) {
            case "INFANTRY" -> "INF";
            case "ARTILLERY" -> "ART";
            case "TANK" -> "TNK";
            case "MOTORIZED_INFANTRY" -> "MOT";
            case "CAVALRY" -> "CAV";
            case "HELICOPTER" -> "HEL";
            default -> type;
        };
    }

    private static String nz(String s) {
        return (s == null ? "" : s);
    }

    // =================================================
    // ARMY SERVICE ACCESS (adapt if your World API differs)
    // =================================================
    private static ArmyService getArmyOrNull() {
        var w = GameContext.getWorldOrNull();
        if (w == null) return null;

        try {
            return (ArmyService) w.getClass().getMethod("getArmyService").invoke(w);
        } catch (Exception ignored) {
            return null;
        }
    }
}