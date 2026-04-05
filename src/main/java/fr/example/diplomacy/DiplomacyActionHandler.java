package fr.example.diplomacy;

import fr.example.GameContext;

public class DiplomacyActionHandler {

    private DiplomacyActionHandler() {}

    public static void declareWar(String targetCountryId) {

        String playerId =
                GameContext.getPlayerCountry().getId();

        DiplomacyService.declareWar(
                playerId,
                targetCountryId
        );

        System.out.println(
                "[DIPLOMACY] WAR declared: "
                        + playerId + " -> " + targetCountryId
        );
    }

    public static void proposeAlliance(String targetCountryId) {

        String playerId =
                GameContext.getPlayerCountry().getId();

        DiplomacyService.signAlliance(
                playerId,
                targetCountryId
        );

        System.out.println(
                "[DIPLOMACY] Alliance proposed: "
                        + playerId + " <-> " + targetCountryId
        );
    }

    public static void signTrade(String targetCountryId) {

        String playerId =
                GameContext.getPlayerCountry().getId();

        // Placeholder : simple amélioration d’opinion
        DiplomacyService.changeOpinion(
                playerId,
                targetCountryId,
                +10
        );

        System.out.println(
                "[DIPLOMACY] Trade signed: "
                        + playerId + " <-> " + targetCountryId
        );
    }
}
