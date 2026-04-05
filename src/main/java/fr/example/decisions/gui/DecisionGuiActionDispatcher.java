// file: src/main/java/fr/example/decisions/gui/DecisionGuiActionDispatcher.java
package fr.example.decisions.gui;

import fr.example.decisions.DecisionDef;
import fr.example.decisions.DecisionService;
import fr.example.gui.GuiContext;
import fr.example.gui.GuiManager;
import fr.example.gui.GuiOverlayManager;

public final class DecisionGuiActionDispatcher {

    private DecisionGuiActionDispatcher() {}

    public static void handle(String actionId, String clicked) {

        if (actionId == null) return;

        // =========================
        // OPEN CATEGORIES
        // =========================
        if ("decisions_open.decisions_categories".equals(actionId)) {
            System.out.println("[DECISIONS][GUI] Open decision categories");
            DecisionGuiController.openCategories();
            GuiManager.open("decisions_categories");
            return;
        }

        // =========================
        // SELECT CATEGORY
        // =========================
        if (actionId.startsWith("decision_categories.select_category")) {

            String index = clicked;
            if (index == null) index = suffixAfterLastDot(actionId);
            if (index == null || index.isBlank()) return;

            System.out.println("[DECISIONS][GUI] Select category index = " + index);

            // ✅ IMPORTANT : persist + inject d'abord
            DecisionGuiController.openCategory(index);

            // ✅ puis openTab (le GuiList verra decisions_list.count)
            GuiManager.openTab("decisions_list");
            return;
        }

        // =========================
        // TAKE DECISION
        // =========================
        if (actionId.startsWith("decisions.take")) {

            String indexStr = clicked;
            if (indexStr == null) indexStr = suffixAfterLastDot(actionId);
            if (indexStr == null || indexStr.isBlank()) return;

            System.out.println("[DECISIONS][GUI] Click take decision index=" + indexStr);

            try {
                int index = Integer.parseInt(indexStr);

                String decisionId =
                        GuiContext.get("decisions_list." + index + ".id");

                System.out.println("[DECISIONS][GUI] Resolved decisionId=" + decisionId);

                DecisionDef def = DecisionService.getDecision(decisionId);
                if (def == null) {
                    System.out.println("[DECISIONS][GUI] ❌ DecisionDef not found");
                    return;
                }

                if (DecisionService.isAvailable(def)) {
                    System.out.println("[DECISIONS][GUI] ✅ Taking decision " + def.id);
                    DecisionService.takeDecision(def);

                    // ✅ refresh data (NE PAS reopenTab ici => évite flicker / reset input)
                    DecisionGuiController.refreshCurrentCategory();

                } else {
                    System.out.println("[DECISIONS][GUI] ⛔ NOT available " + def.id);
                }

            } catch (NumberFormatException e) {
                System.err.println("[DECISIONS][GUI] Invalid decision index: " + indexStr);
            }

            return;
        }

        // =========================
        // BACK
        // =========================
        if ("back.to.categories".equals(actionId)) {
            System.out.println("[DECISIONS][GUI] Back to categories");

            // on ferme le tab (si ouvert) puis on rouvre l’écran catégories
            GuiOverlayManager.closeTab();

            DecisionGuiController.openCategories();
            GuiManager.open("decisions_categories");
        }
    }

    private static String suffixAfterLastDot(String s) {
        if (s == null) return null;
        int idx = s.lastIndexOf('.');
        if (idx == -1 || idx == s.length() - 1) return null;
        return s.substring(idx + 1);
    }
}
