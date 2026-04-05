package fr.example.gui.advisors;

import fr.example.gui.GuiContext;
import fr.example.gui.GuiManager;
import fr.example.gui.GuiOverlayManager;

import java.lang.reflect.Method;

/**
 * AdvisorGuiActionDispatcher — COS WM
 */
public final class AdvisorGuiActionDispatcher {

    private AdvisorGuiActionDispatcher() {}

    public static void handle(String action, String arg) {

        if (action == null) return;

        switch (action) {

            case "open_slots" -> {
                openTabCompat("advisors");
                AdvisorGuiController.update();
            }

            case "close_tab" -> {
                GuiOverlayManager.closeTab();
            }

            case "slot_rowcol" -> {
                int slotIndex = parseRowColToFlatIndex(arg);
                GuiContext.set("advisors.selected_slot", String.valueOf(slotIndex));

                openTabCompat("advisors_selection");
                AdvisorGuiController.update();
            }

            case "pick" -> {
                // ✅ arg peut être "row.col" (depuis gui) OU "flat"
                int flatIndex = parseRowColToFlatIndexOrFlat(arg);

                // pick => pending + open advisors_ministry (fait par le controller)
                AdvisorGuiController.pickAdvisor(String.valueOf(flatIndex));

                // IMPORTANT:
                // On ne ré-ouvre plus advisors ici, sinon on cache le tab ministry.
                // Le retour à advisors se fait après choose_ministry.
            }

            // ✅ NEW : choix ministère
            case "choose_ministry" -> {
                // arg attendu: "WAR", "ECONOMY", ...
                AdvisorGuiController.chooseMinistry(arg);

                // retour visuel
                openTabCompat("advisors");
                AdvisorGuiController.update();
            }

            default -> {
                // no-op
            }
        }
    }

    // =================================================
    // COMPAT openTab (évite "Expected 2 arguments")
    // =================================================
    private static void openTabCompat(String tabId) {

        if (tabId == null || tabId.isBlank()) return;

        try {
            Method m = GuiManager.class.getMethod("openTab", String.class);
            m.invoke(null, tabId);
            return;
        } catch (NoSuchMethodException ignored) {
        } catch (Exception e) {
            System.err.println("[ADVISORS][GUI] openTab(String) failed: " + e);
            return;
        }

        try {
            Method m = GuiManager.class.getMethod("openTab", String.class, boolean.class);
            m.invoke(null, tabId, true);
            return;
        } catch (NoSuchMethodException ignored) {
        } catch (Exception e) {
            System.err.println("[ADVISORS][GUI] openTab(String, boolean) failed: " + e);
            return;
        }

        try {
            Method m = GuiManager.class.getMethod("openTab", String.class, String.class);
            m.invoke(null, tabId, null);
            return;
        } catch (NoSuchMethodException ignored) {
        } catch (Exception e) {
            System.err.println("[ADVISORS][GUI] openTab(String, String) failed: " + e);
            return;
        }

        System.err.println("[ADVISORS][GUI] No compatible openTab(...) found for tabId=" + tabId);
    }

    private static int parseRowColToFlatIndexOrFlat(String raw) {
        if (raw == null) return 0;
        String s = raw.trim();
        if (s.isEmpty()) return 0;

        // row.col
        if (s.contains(".")) {
            return parseRowColToFlatIndex(s);
        }

        // flat
        return parseIntSafe(s, 0);
    }

    /** row.col -> row*2 + col */
    private static int parseRowColToFlatIndex(String rc) {
        if (rc == null) return 0;
        String s = rc.trim();
        if (s.isEmpty()) return 0;

        String[] parts = s.split("\\.");
        int row = (parts.length > 0) ? parseIntSafe(parts[0], 0) : 0;
        int col = (parts.length > 1) ? parseIntSafe(parts[1], 0) : 0;

        if (row < 0) row = 0;
        if (col < 0) col = 0;
        if (col > 1) col = 1;

        return row * 2 + col;
    }

    private static int parseIntSafe(String v, int def) {
        try {
            if (v == null) return def;
            return Integer.parseInt(v.trim());
        } catch (Exception e) {
            return def;
        }
    }
}
