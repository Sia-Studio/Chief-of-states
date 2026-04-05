package fr.example.map.ui;

import fr.example.map.State;
import fr.example.map.country.CountryData;
import fr.example.map.country.CountryService;
import fr.example.translations.TranslationManager;
import fr.example.ui.NanoVGRenderer;

import java.util.Locale;

public final class StateInfoPanel {

    private StateInfoPanel() {}

    public static void render(
            float mouseX,
            float mouseY,
            State state,
            Integer cantonId,
            int mapX,
            int mapY,
            float mapZ,
            int screenWidth,
            int screenHeight
    ) {
        if (state == null) return;

        String stateId = safe(state.getId());
        String ownerId = safe(state.getOwner());
        String cantonStr = cantonId != null ? String.valueOf(cantonId) : "-";
        String typeStr = state.getType() != null ? String.valueOf(state.getType()) : "-";

        String stateName = resolveStateName(stateId);
        String ownerName = resolveCountryName(ownerId);

        float w = 460;
        float h = 146;

        float x = mouseX - w - 12;
        float y = mouseY + 8;

        if (x < 10) x = mouseX + 12;
        if (x + w > screenWidth - 10) x = screenWidth - w - 10;
        if (y + h > screenHeight - 10) y = screenHeight - h - 10;
        if (y < 10) y = 10;

        NanoVGRenderer.drawPanel(x, y, w, h, 0.78f);

        NanoVGRenderer.drawText(
                x + 10, y + 18,
                "State: " + stateName + " (" + stateId + ")", 16
        );

        NanoVGRenderer.drawText(
                x + 10, y + 40,
                "Owner: " + ownerName + " (" + ownerId + ")", 14
        );

        NanoVGRenderer.drawText(
                x + 10, y + 62,
                "Type: " + typeStr, 14
        );

        NanoVGRenderer.drawText(
                x + 10, y + 84,
                "Canton: " + cantonStr, 14
        );

        NanoVGRenderer.drawText(
                x + 10, y + 106,
                "Map: x=" + mapX + "  y=" + mapY + "  z=" + String.format(Locale.US, "%.3f", mapZ),
                14
        );
    }

    private static String resolveStateName(String stateId) {
        if (stateId == null || stateId.isBlank()) return "-";

        String key = stateId.trim();

        String translated = TranslationManager.trAuto(key);
        if (translated != null
                && !translated.isBlank()
                && !translated.equals(key)) {
            return translated;
        }

        translated = TranslationManager.trAuto("$" + key);
        if (translated != null
                && !translated.isBlank()
                && !translated.equals("$" + key)
                && !translated.equals(key)) {
            return translated;
        }

        return key;
    }

    private static String resolveCountryName(String ownerId) {
        if (ownerId == null || ownerId.isBlank()) return "-";

        String key = ownerId.trim();

        // ✅ règle projet : affichage via traduction de l'ID
        String translated = TranslationManager.trAuto(key);
        if (translated != null
                && !translated.isBlank()
                && !translated.equals(key)) {
            return translated;
        }

        // fallback éventuel sur traduction forcée
        translated = TranslationManager.trAuto("$" + key);
        if (translated != null
                && !translated.isBlank()
                && !translated.equals("$" + key)
                && !translated.equals(key)) {
            return translated;
        }

        return key;
    }

    private static String safe(String s) {
        return (s == null || s.isBlank()) ? "-" : s;
    }
}