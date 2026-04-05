package fr.example.diplomacy;

import fr.example.GameContext;
import fr.example.map.country.CountryData;
import fr.example.map.country.CountryService;

public final class DiplomacyContext {

    private static String targetCountryId;

    private DiplomacyContext() {}

    // =========================
    // TARGET
    // =========================

    public static void setTargetCountry(String countryId) {
        targetCountryId = countryId;
    }

    public static boolean hasTargetCountry() {
        return targetCountryId != null;
    }

    public static String getTargetCountryId() {
        return targetCountryId;
    }

    public static CountryData getTargetCountry() {
        if (targetCountryId == null) return null;
        return CountryService.getById(targetCountryId);
    }

    public static void clear() {
        targetCountryId = null;
    }

    // =========================
    // DIPLO DATA
    // =========================

    public static DiplomaticRelation getRelation() {

        if (!hasTargetCountry()) return null;

        String player =
                GameContext.getPlayerCountry().getId();

        return DiplomacyService.getRelation(
                player,
                targetCountryId
        );
    }

    public static String getRelationString() {
        DiplomaticRelation r = getRelation();
        return r == null ? "" : r.getType().name();
    }

    public static int getOpinion() {
        DiplomaticRelation r = getRelation();
        return r == null ? 0 : r.getOpinion();
    }
}
