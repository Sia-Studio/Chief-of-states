// file: src/main/java/fr/example/title/TitleRuntimeService.java
package fr.example.title;

import fr.example.game.country.CountryRuntime;
import fr.example.map.country.CountryData;

import java.util.List;

public final class TitleRuntimeService {

    private TitleRuntimeService() {}

    public static void addTitle(CountryRuntime country, String titleId) {
        if (country == null || titleId == null || titleId.isBlank()) return;

        TitleDef def = TitleRegistry.getById(titleId.trim());
        if (def == null) {
            System.err.println("[TITLE] addTitle ignored, unknown title: " + titleId);
            return;
        }

        country.addActiveTitleId(def.getId());
    }

    public static void setTitle(CountryRuntime country, String titleId) {
        if (country == null || titleId == null || titleId.isBlank()) return;

        TitleDef def = TitleRegistry.getById(titleId.trim());
        if (def == null) {
            System.err.println("[TITLE] setTitle ignored, unknown title: " + titleId);
            return;
        }

        country.clearActiveTitles();
        country.addActiveTitleId(def.getId());
    }

    public static void removeTitle(CountryRuntime country, String titleId) {
        if (country == null || titleId == null || titleId.isBlank()) return;
        country.removeActiveTitleId(titleId.trim());
    }

    public static void clearTitles(CountryRuntime country) {
        if (country == null) return;
        country.clearActiveTitles();
    }

    /**
     * Seed initial depuis CountryData :
     * - priorité au nouveau champ "titles"
     * - fallback sur l'ancien champ "title"
     */
    public static void seedLegacyStartingTitle(CountryRuntime country) {
        if (country == null) return;

        CountryData data = country.getData();
        if (data == null) return;

        List<String> titleIds = data.getTitleIds();
        if (titleIds != null && !titleIds.isEmpty()) {
            for (String id : titleIds) {
                if (id == null || id.isBlank()) continue;

                TitleDef def = TitleRegistry.getById(id.trim());
                if (def == null) {
                    System.err.println("[TITLE] Country starting title not found: " + id + " for " + country.getId());
                    continue;
                }

                country.addActiveTitleId(def.getId());
            }
            return;
        }

        String legacy = data.getTitleId();
        if (legacy == null || legacy.isBlank()) return;

        TitleDef def = TitleRegistry.getById(legacy.trim());
        if (def == null) {
            System.err.println("[TITLE] Legacy country title not found: " + legacy + " for " + country.getId());
            return;
        }

        country.addActiveTitleId(def.getId());
    }
}