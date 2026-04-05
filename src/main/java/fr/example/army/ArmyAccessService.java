// file: src/main/java/fr/example/army/ArmyAccessService.java
package fr.example.army;

import fr.example.diplomacy.DiplomacyService;
import fr.example.diplomacy.DiplomaticRelation;
import fr.example.diplomacy.RelationType;
import fr.example.game.country.CountryRuntime;
import fr.example.map.StateService;

/**
 * Règles de déplacement des armées.
 *
 * Source de vérité :
 * - StateService → CountryRuntime
 * - DiplomacyService → relations
 */
public final class ArmyAccessService {

    private ArmyAccessService() {}

    public static boolean canEnter(
            String movingCountryId,
            int fromCantonId,
            int targetCantonId,
            Object provider // volontairement ignoré
    ) {
        if (movingCountryId == null) return false;

        CountryRuntime moving =
                StateService.getCountryOfCanton(fromCantonId);

        CountryRuntime target =
                StateService.getCountryOfCanton(targetCantonId);

        // 🔥 SÉCURITÉ (ne devrait plus arriver après fix StateService)
        if (moving == null || target == null) {
            System.out.println("[ARMY][ACCESS] BLOCK null owner "
                    + "from=" + fromCantonId
                    + " target=" + targetCantonId);
            return false;
        }

        String a = moving.getId();
        String b = target.getId();

        // =================================================
        // RÈGLES DE PASSAGE
        // =================================================

        // même pays
        if (a.equals(b)) return true;

        // allié
        if (isAlly(a, b)) return true;

        // guerre
        if (isAtWar(a, b)) return true;

        // accès militaire
        if (hasMilitaryAccess(a, b)) return true;

        // sinon bloqué
        return false;
    }

    // =================================================
    // RELATIONS
    // =================================================
    private static boolean isAlly(String a, String b) {
        DiplomaticRelation rel =
                DiplomacyService.getRelation(a, b);

        return rel != null
                && rel.getType() == RelationType.ALLY;
    }

    private static boolean isAtWar(String a, String b) {
        DiplomaticRelation rel =
                DiplomacyService.getRelation(a, b);

        return rel != null
                && rel.isAtWar();
    }

    private static boolean hasMilitaryAccess(String a, String b) {
        // TODO : futur système data-driven
        return false;
    }
}