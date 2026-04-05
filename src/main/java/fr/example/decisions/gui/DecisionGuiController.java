// file: src/main/java/fr/example/decisions/gui/DecisionGuiController.java
package fr.example.decisions.gui;

import fr.example.decisions.DecisionCategoryDef;
import fr.example.decisions.DecisionDef;
import fr.example.decisions.DecisionService;
import fr.example.gui.GuiContext;
import fr.example.gui.tooltip.DecisionTooltipBuilder;

import java.util.List;

public final class DecisionGuiController {

    /** ✅ Sélection persistante (doit survivre aux reopen/reparse/rebuild). */
    private static final String KEY_SELECTED_CATEGORY_ID = "decisions.selected_category_id";
    private static final String KEY_SELECTED_CATEGORY_NAME = "selected_category";

    private static String selectedCategoryId;

    private DecisionGuiController() {}

    public static void openCategories() {

        List<DecisionCategoryDef> categories =
                DecisionService.getVisibleCategories();

        System.out.println("[DECISIONS][GUI] Open decision categories size=" + categories.size());

        GuiContext.clearPrefix("decision_categories.");
        GuiContext.set("decision_categories.count", String.valueOf(categories.size()));

        for (int i = 0; i < categories.size(); i++) {
            DecisionCategoryDef c = categories.get(i);

            GuiContext.set("decision_categories." + i + ".id", c.id);
            GuiContext.set("decision_categories." + i + ".name", c.id);
            GuiContext.set("decision_categories." + i + ".icon", c.icon);
            GuiContext.set("decision_categories." + i + ".background", c.background);
        }

        // ✅ reset sélection (on est dans l’écran catégories)
        selectedCategoryId = null;
        GuiContext.set(KEY_SELECTED_CATEGORY_ID, "");
        GuiContext.set(KEY_SELECTED_CATEGORY_NAME, "");

        // optionnel : vider la liste des décisions
        GuiContext.clearPrefix("decisions_list.");
        GuiContext.set("decisions_list.count", "0");
    }

    public static void openCategory(String clicked) {

        if (clicked == null || clicked.isBlank()) return;

        Integer idx = tryParseInt(clicked.trim());
        if (idx != null) {
            selectCategoryByIndex(idx);
            return;
        }

        selectCategoryById(clicked.trim());
    }

    private static void selectCategoryByIndex(int index) {

        String id = GuiContext.get("decision_categories." + index + ".id");
        if (id == null || id.isBlank()) {
            System.err.println("[DECISIONS][GUI] Category id not found for index=" + index);
            return;
        }

        selectCategoryById(id.trim());
    }

    private static void selectCategoryById(String categoryId) {

        if (categoryId == null || categoryId.isBlank()) return;

        // ✅ persistance UI
        selectedCategoryId = categoryId;
        GuiContext.set(KEY_SELECTED_CATEGORY_ID, categoryId);
        GuiContext.set(KEY_SELECTED_CATEGORY_NAME, categoryId);

        openDecisionsForCategory(categoryId);

        System.out.println("[DECISIONS][GUI] decisions_list.count=" + GuiContext.get("decisions_list.count"));
    }

    private static void openDecisionsForCategory(String categoryId) {

        System.out.println("[DECISIONS][GUI] Open decisions for category=" + categoryId);

        List<DecisionDef> list =
                DecisionService.getDecisionsForCategory(categoryId);

        System.out.println("[DECISIONS][GUI] Decisions in category=" + list.size());

        GuiContext.clearPrefix("decisions_list.");

        GuiContext.set("decisions_list.count", String.valueOf(list.size()));

        for (int i = 0; i < list.size(); i++) {

            DecisionDef d = list.get(i);

            GuiContext.set("decisions_list." + i + ".id", d.id);
            GuiContext.set("decisions_list." + i + ".name", d.id);

            GuiContext.set(
                    "decisions_list." + i + ".icon",
                    "textures/icons/decisions/" + d.id + ".png"
            );

            GuiContext.set(
                    "decisions_list." + i + ".cost",
                    d.cost != null ? d.cost.toString() : "0"
            );

            boolean enabled = DecisionService.isAvailable(d);
            GuiContext.set("decisions_list." + i + ".enabled", String.valueOf(enabled));

            String tip = DecisionTooltipBuilder.build(d);
            GuiContext.set("decisions_list." + i + ".tooltip", tip != null ? tip : "");
        }

        // ✅ DEBUG : vérifie qu'on a bien un tooltip injecté
        System.out.println("[DECISIONS][GUI] tip0=" + GuiContext.get("decisions_list.0.tooltip"));
    }


    public static void refreshCurrentCategory() {

        // ✅ relit depuis GuiContext si le champ statique a été reset par un reload quelconque
        if (selectedCategoryId == null || selectedCategoryId.isBlank()) {
            String fromCtx = GuiContext.get(KEY_SELECTED_CATEGORY_ID);
            if (fromCtx != null && !fromCtx.isBlank()) {
                selectedCategoryId = fromCtx.trim();
            }
        }

        if (selectedCategoryId == null || selectedCategoryId.isBlank()) {
            System.out.println("[DECISIONS][GUI] No selected category to refresh");
            return;
        }

        System.out.println("[DECISIONS][GUI] Refresh category=" + selectedCategoryId);
        GuiContext.set(KEY_SELECTED_CATEGORY_NAME, selectedCategoryId); // sécurité UI
        openDecisionsForCategory(selectedCategoryId);

        System.out.println("[DECISIONS][GUI] decisions_list.count=" + GuiContext.get("decisions_list.count"));
    }

    private static Integer tryParseInt(String s) {
        try {
            return Integer.parseInt(s);
        } catch (Exception e) {
            return null;
        }
    }
}
