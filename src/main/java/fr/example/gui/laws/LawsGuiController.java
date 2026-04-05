// file: src/main/java/fr/example/gui/laws/LawsGuiController.java
package fr.example.gui.laws;

import fr.example.GameContext;
import fr.example.game.country.CountryRuntime;
import fr.example.gui.GuiContext;
import fr.example.laws.Law;
import fr.example.laws.LawCategoryRegistry;
import fr.example.laws.LawDatabase;
import fr.example.laws.LawSlot;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class LawsGuiController {

    private static final String UNKNOWN_LAW_ICON = "textures/laws/unknown_law.png";

    // traduction
    private static final String NO_ACTIVE_LAW_KEY = "&laws_no_active_law";

    private LawsGuiController() {}

    // =================================================
    // OPEN TAB — OVERVIEW
    // =================================================
    public static void onOpen() {

        System.out.println("[LAWS][GUI] Open laws overview");

        GuiContext.clearPrefix("laws.");

        CountryRuntime country = GameContext.getPlayerCountry();

        Map<String, List<String>> categories = LawCategoryRegistry.getAll();

        // -------------------------
        // CATEGORIES
        // -------------------------
        List<String> categoryIds = new ArrayList<>(categories.keySet());

        GuiContext.set("laws.categories.count", Integer.toString(categoryIds.size()));

        for (int i = 0; i < categoryIds.size(); i++) {
            GuiContext.set("laws.categories." + i + ".id", categoryIds.get(i));
        }

        // -------------------------
        // SLOTS GRID (ALL)
        // -------------------------
        List<String> allSlots = new ArrayList<>();
        for (List<String> slots : categories.values()) {
            if (slots != null) allSlots.addAll(slots);
        }

        GuiContext.set("laws.slots.count", Integer.toString(allSlots.size()));

        for (int i = 0; i < allSlots.size(); i++) {

            String slotId = allSlots.get(i);
            LawSlot slot = LawDatabase.getSlot(slotId);

            GuiContext.set("laws.slots." + i + ".id", slotId);
            GuiContext.set("laws.slots." + i + ".name", slot != null ? slot.getSlotId() : slotId);

            Law activeLaw = null;
            String activeLawId = null;

            if (country != null && slot != null) {
                activeLawId = country.getActiveLawId(slotId);
                activeLaw = slot.findLawById(activeLawId);
            }

            String icon = UNKNOWN_LAW_ICON;
            String activeName = NO_ACTIVE_LAW_KEY;

            if (activeLaw != null) {

                if (activeLaw.getIcon() != null && !activeLaw.getIcon().isBlank()) {
                    icon = activeLaw.getIcon();
                }

                if (activeLaw.getName() != null && !activeLaw.getName().isBlank()) {
                    activeName = activeLaw.getName();
                }
                else if (activeLaw.getId() != null && !activeLaw.getId().isBlank()) {
                    activeName = activeLaw.getId();
                }
            }

            GuiContext.set("laws.slots." + i + ".icon", icon);
            GuiContext.set("laws.slots." + i + ".active_name", activeName);
            GuiContext.set("laws.slots." + i + ".active_id", activeLawId == null ? "" : activeLawId);

            System.out.println("[LAWS][GUI] slot=" + slotId
                    + " activeLawId=" + (activeLawId == null ? "none" : activeLawId)
                    + " icon=" + icon);
        }

        GuiContext.clearPrefix("laws.list.");

        NationalLawsGuiController.injectForPlayerCountry();

        System.out.println("[LAWS][GUI] Slots displayed = " + allSlots.size());
    }
}