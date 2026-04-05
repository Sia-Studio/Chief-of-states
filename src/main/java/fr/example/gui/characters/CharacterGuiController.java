// file: src/main/java/fr/example/gui/characters/CharacterGuiController.java
package fr.example.gui.characters;

import fr.example.characters.CharacterData;
import fr.example.gui.GuiContext;
import fr.example.map.country.CountryData;
import fr.example.map.country.CountryService;

import java.util.List;

public final class CharacterGuiController {

    private static final String UNKNOWN_NAME = "&common.unknown";
    private static final String UNKNOWN_PORTRAIT = "textures/characters/Portrait_Unknown.png";
    private static final String DEFAULT_OFFICE = "textures/offices/presidential_office.png";

    private CharacterGuiController() {}

    public static void openCharacter(CharacterData c, String countryId, String role) {
        GuiContext.clearPrefix("characters.selected.");

        GuiContext.set("characters.selected.country_id", safe(countryId, ""));
        GuiContext.set("characters.selected.role_key", safe(role, ""));

        if (c == null) {
            injectNullCharacter(countryId, role);
            return;
        }

        GuiContext.set("characters.selected.id", safe(c.getId(), ""));
        GuiContext.set("characters.selected.name", safe(c.getName(), UNKNOWN_NAME));
        GuiContext.set("characters.selected.role", resolveRoleLabel(role));
        GuiContext.set("characters.selected.country", resolveCountryName(countryId));
        GuiContext.set("characters.selected.party", resolveParty(c));
        GuiContext.set("characters.selected.age", String.valueOf(c.getAge()));
        GuiContext.set("characters.selected.popularity", formatPopularity(c.getPopularity()));
        GuiContext.set("characters.selected.portrait", safe(c.getPortraitTexture(), UNKNOWN_PORTRAIT));
        GuiContext.set("characters.selected.office_picture", resolveOfficePicture(role));
        GuiContext.set("characters.selected.biography", safe(c.getBiography(), "&common.unknown"));

        injectTraits(c.getTraits());
    }

    private static void injectNullCharacter(String countryId, String role) {
        GuiContext.set("characters.selected.id", "");
        GuiContext.set("characters.selected.name", UNKNOWN_NAME);
        GuiContext.set("characters.selected.role", resolveRoleLabel(role));
        GuiContext.set("characters.selected.country", resolveCountryName(countryId));
        GuiContext.set("characters.selected.party", "&common.unknown");
        GuiContext.set("characters.selected.age", "0");
        GuiContext.set("characters.selected.popularity", "0%");
        GuiContext.set("characters.selected.portrait", UNKNOWN_PORTRAIT);
        GuiContext.set("characters.selected.office_picture", resolveOfficePicture(role));
        GuiContext.set("characters.selected.biography", "&common.unknown");
        GuiContext.set("characters.selected.traits.count", "0");
    }

    private static void injectTraits(List<String> traits) {
        GuiContext.clearPrefix("characters.selected.traits.");

        if (traits == null || traits.isEmpty()) {
            GuiContext.set("characters.selected.traits.count", "0");
            return;
        }

        int i = 0;
        for (String trait : traits) {
            if (trait == null || trait.isBlank()) continue;
            GuiContext.set("characters.selected.traits." + i + ".name", trait);
            i++;
        }

        GuiContext.set("characters.selected.traits.count", String.valueOf(i));
    }

    private static String resolveCountryName(String countryId) {
        if (countryId == null || countryId.isBlank()) {
            return "&common.unknown";
        }

        try {
            CountryData c = CountryService.getById(countryId);
            if (c != null) {
                try {
                    String n = c.getName();
                    if (n != null && !n.isBlank()) {
                        return n;
                    }
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }

        return countryId;
    }

    private static String resolveParty(CharacterData c) {
        if (c == null) return "&common.unknown";
        String p = c.getParty();
        if (p == null || p.isBlank()) return "&common.unknown";
        return p;
    }

    private static String resolveRoleLabel(String role) {
        if (role == null || role.isBlank()) return "Personnage";

        return switch (role) {
            case "monarch" -> "Monarque";
            case "heir" -> "Héritier";
            case "president" -> "Président";
            case "representant" -> "Représentant";
            case "general_secretary" -> "Secrétaire général";
            case "dictator" -> "Dictateur";
            case "cardinal" -> "Cardinal";
            case "pm", "prime_minister", "head_of_government" -> "Chef du gouvernement";
            case "party_leader" -> "Chef de parti";
            case "advisor" -> "Conseiller";
            default -> role;
        };
    }

    private static String resolveOfficePicture(String role) {
        if (role == null || role.isBlank()) return DEFAULT_OFFICE;

        return switch (role) {
            case "monarch" -> "textures/offices/monarch_office.png";
            case "heir" -> "textures/offices/heir_office.png";
            case "president" -> "textures/offices/presidential_office.png";
            case "representant" -> "textures/offices/representant_office.png";
            case "general_secretary" -> "textures/offices/general_secretary_office.png";
            case "dictator" -> "textures/offices/dictator_office.png";
            case "cardinal" -> "textures/offices/cardinal_office.png";
            case "pm", "prime_minister", "head_of_government" ->
                    "textures/offices/prime_minister_office.png";
            default -> DEFAULT_OFFICE;
        };
    }

    private static String formatPopularity(double v) {
        int pct;
        if (v <= 1.0) pct = (int) Math.round(v * 100.0);
        else pct = (int) Math.round(v);

        if (pct < 0) pct = 0;
        return pct + "%";
    }

    private static String safe(String v, String def) {
        return (v == null || v.isBlank()) ? def : v;
    }
}