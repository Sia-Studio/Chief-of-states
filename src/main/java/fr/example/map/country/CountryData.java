// file: src/main/java/fr/example/map/country/CountryData.java
package fr.example.map.country;

import javax.swing.ImageIcon;
import java.util.List;
import java.util.Map;

/**
 * Donnée pays immutable (runtime).
 *
 * RÈGLES DÉFINITIVES :
 * - On N'UTILISE PLUS "name" pour l'affichage → l'affichage se fait via TR de l'ID
 * - On N'UTILISE PLUS "flag" en JSON → flag = "textures/flags/DRP_<ID>.png"
 * - On N'UTILISE PLUS les rôles au niveau CountryData
 *   -> les rôles institutionnels sont désormais pilotés par CountryRuntime + lois
 */
public final class CountryData {

    // =========================
    // CORE
    // =========================
    private final String id;

    /** Conservé uniquement pour debug éventuel (non utilisé pour l'affichage). */
    private final String rawName;

    private final String hexa;
    private final int capital;
    private final String rulingParty;

    // =========================
    // CULTURE
    // =========================
    private final String culture;

    // =========================
    // ✅ TITLE OVERRIDE / SEEDS
    // =========================
    private final String titleId;        // legacy compat
    private final List<String> titleIds; // nouveau format multi-titles

    // =========================
    // GUI / RENDER
    // =========================
    private final String flagPath;
    private final ImageIcon flagIcon;

    // =========================
    // CHARACTERS
    // =========================
    private final List<String> characterIds;

    // =========================
    // STARTING LAWS
    // =========================
    private final Map<String, String> startingLaws;

    public CountryData(
            String id,
            String rawName,
            String hexa,
            int capital,
            String rulingParty,
            String culture,
            String titleId,
            List<String> titleIds,
            String flagPath,
            ImageIcon flagIcon,
            List<String> characterIds,
            Map<String, String> startingLaws
    ) {
        this.id = (id != null ? id : "");
        this.rawName = rawName;
        this.hexa = hexa;
        this.capital = capital;
        this.rulingParty = rulingParty;
        this.culture = culture;
        this.titleId = titleId;
        this.titleIds = (titleIds != null) ? List.copyOf(titleIds) : List.of();
        this.flagPath = flagPath;
        this.flagIcon = flagIcon;

        this.characterIds = (characterIds != null)
                ? List.copyOf(characterIds)
                : List.of();

        this.startingLaws = (startingLaws != null)
                ? Map.copyOf(startingLaws)
                : Map.of();
    }

    public String getId() { return id; }

    public String getName() { return id; }

    public String getRawName() { return rawName; }

    public String getHexa() { return hexa; }
    public int getCapital() { return capital; }
    public String getRulingParty() { return rulingParty; }

    public String getCulture() { return culture; }

    /**
     * Compat legacy : ancien champ JSON "title"
     */
    public String getTitleId() { return titleId; }

    /**
     * Nouveau champ JSON "titles"
     */
    public List<String> getTitleIds() { return titleIds; }

    public boolean hasTitleIds() {
        return titleIds != null && !titleIds.isEmpty();
    }

    public List<String> getCharacterIds() { return characterIds; }

    public Map<String, String> getStartingLaws() { return startingLaws; }

    public String getFlagPath() { return flagPath; }
    public ImageIcon getFlagIcon() { return flagIcon; }

    @Override
    public String toString() {
        return id;
    }
}