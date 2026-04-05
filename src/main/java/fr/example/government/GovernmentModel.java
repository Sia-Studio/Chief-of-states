// file: src/main/java/fr/example/government/GovernmentModel.java
package fr.example.government;

import java.util.Locale;
import java.util.Objects;

/**
 * GovernmentModel = composition des 4 statuts.
 *
 * IMPORTANT COS WM:
 * - Ce modèle est "data" et peut être stocké dans CountryRuntime
 * - Le nom principal du gouvernement suit désormais :
 *   &gov.<representation>.<executive>
 */
public final class GovernmentModel {

    private final RepresentationType representation;
    private final ExecutiveSystemType executive;
    private final SuffrageType suffrage;
    private final PartySystemType partySystem;

    public GovernmentModel(RepresentationType representation,
                           ExecutiveSystemType executive,
                           SuffrageType suffrage,
                           PartySystemType partySystem) {
        this.representation = Objects.requireNonNull(representation, "representation");
        this.executive = Objects.requireNonNull(executive, "executive");
        this.suffrage = Objects.requireNonNull(suffrage, "suffrage");
        this.partySystem = Objects.requireNonNull(partySystem, "partySystem");
    }

    public RepresentationType getRepresentation() {
        return representation;
    }

    public ExecutiveSystemType getExecutive() {
        return executive;
    }

    public SuffrageType getSuffrage() {
        return suffrage;
    }

    public PartySystemType getPartySystem() {
        return partySystem;
    }

    /**
     * Clé de traduction principale voulue par COS WM.
     * Exemple :
     * &gov.monarchy.parliamentary
     * &gov.republic.presidential
     */
    public String buildGovernmentNameKey() {
        return "&gov."
                + id(representation) + "."
                + id(executive);
    }

    public LawAccessMode getLawAccessMode() {
        switch (executive) {
            case ABSOLUTE:
            case PRESIDENTIAL:
                return LawAccessMode.REPRESENTATIVE;

            case PARLIAMENTARY:
                return LawAccessMode.PARLIAMENT;

            case ABSOLUTE_DIRECT:
                return LawAccessMode.DIRECT_DEMOCRACY;

            case COUNCIL_SYSTEM:
                return LawAccessMode.COUNCILS;

            case FARMER_VOTE:
                return LawAccessMode.FARMERS;

            case ANARCHIC:
            default:
                return LawAccessMode.NONE;
        }
    }

    /**
     * Règles de compatibilité (validation centrale).
     * Retourne null si OK, sinon un message (debug/log).
     */
    public String validate() {

        if (executive == ExecutiveSystemType.ANARCHIC
                && representation != RepresentationType.DEMOCRACY) {
            return "ANARCHIC requires representation=DEMOCRACY";
        }

        if (suffrage == SuffrageType.COOPERATIVE
                && executive != ExecutiveSystemType.COUNCIL_SYSTEM) {
            return "COOPERATIVE suffrage requires executive=COUNCIL_SYSTEM";
        }

        if (representation == RepresentationType.DICTATORSHIP) {
            if (executive == ExecutiveSystemType.ABSOLUTE_DIRECT
                    || executive == ExecutiveSystemType.PARLIAMENTARY) {
                return "DICTATORSHIP representation incompatible with executive=" + executive;
            }
        }

        return null;
    }

    private static String id(Enum<?> e) {
        return e.name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String toString() {
        return "GovernmentModel{" +
                "representation=" + representation +
                ", executive=" + executive +
                ", suffrage=" + suffrage +
                ", partySystem=" + partySystem +
                '}';
    }
}