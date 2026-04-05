package fr.example.map.country.selection;

import fr.example.characters.CharacterRegistry;
import fr.example.conditions.ConditionContext;
import fr.example.gui.GuiContext;
import fr.example.characters.CharacterData;
import fr.example.map.country.CountryData;

/**
 * Injection des informations du pays sélectionné
 * dans le GUI.
 *
 * ⚠️ NE TOUCHE PAS AU GAMESTATE
 * ⚠️ NE CRÉE RIEN
 * ⚠️ NE RÉSOUT RIEN
 */
public final class GuiCountrySelectionController {

    private static final String GENERIC_PRESIDENT =
            "textures/portraits/generic_president.png";
    private static final String GENERIC_PM =
            "textures/portraits/generic_pm.png";

    private GuiCountrySelectionController() {}

    // =================================================
    // UPDATE
    // =================================================
    public static void update(CountryData c) {

        if (c == null) {
            clear();
            return;
        }

        System.out.println(
                "[GUI] Country UI update " + c.getId()
        );

        // =========================
        // COUNTRY CORE
        // =========================
        set("country_id", c.getId());
        set("country_name", c.getName());
        set("country_flag", c.getFlagPath());

        // =========================
        // CHARACTERS (RUNTIME)
        // =========================
        applyRole(
                c.getId(),
                "president",
                "character_president_name",
                "character_president_portrait",
                GENERIC_PRESIDENT
        );

        applyRole(
                c.getId(),
                "pm",
                "character_pm_name",
                "character_pm_portrait",
                GENERIC_PM
        );

        // =========================
        // CONDITIONS
        // =========================
        ConditionContext ctx = GuiContext.getConditionContext();
        ctx.setCountryId(c.getId());
        ctx.setRulingParty(c.getRulingParty());
    }

    // =================================================
    // CLEAR
    // =================================================
    public static void clear() {

        set("country_id", "DRP_None");
        set("country_name", "Aucun pays");
        set("country_flag", "textures/flags/DRP_None.png");

        set("character_president_name", "");
        set("character_president_portrait", GENERIC_PRESIDENT);

        set("character_pm_name", "");
        set("character_pm_portrait", GENERIC_PM);

        ConditionContext ctx = GuiContext.getConditionContext();
        ctx.setCountryId(null);
        ctx.setRulingParty(null);
    }

    // =================================================
    // HELPERS
    // =================================================
    private static void set(String key, String value) {
        GuiContext.set(key, value != null ? value : "");
    }

    private static void applyRole(
            String countryId,
            String role,
            String nameKey,
            String portraitKey,
            String fallbackPortrait
    ) {
        CharacterData c =
                CharacterRegistry.getSingleForRole(
                        countryId,
                        role
                );

        set(nameKey, c != null ? c.getName() : "");
        set(
                portraitKey,
                (c != null && c.getPortraitTexture() != null)
                        ? c.getPortraitTexture()
                        : fallbackPortrait
        );
    }
}
