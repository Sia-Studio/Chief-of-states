package fr.example.diplomacy;

import java.util.HashMap;
import java.util.Map;

public class DiplomacyService {

    private static final Map<String, DiplomacyData> DATA =
            new HashMap<>();

    // =========================
    // LOAD
    // =========================
    public static DiplomacyData load(String countryId) {
        return DATA.computeIfAbsent(
                countryId,
                DiplomacyData::new
        );
    }

    // =========================
    // GET RELATION
    // =========================
    public static DiplomaticRelation getRelation(
            String countryA,
            String countryB
    ) {
        DiplomacyData data = load(countryA);
        return data.getOrCreateRelation(countryB);
    }

    // =========================
    // ACTIONS
    // =========================
    public static void declareWar(String a, String b) {
        DiplomaticRelation ab = getRelation(a, b);
        DiplomaticRelation ba = getRelation(b, a);

        ab.setType(RelationType.WAR);
        ba.setType(RelationType.WAR);

        ab.setAtWar(true);
        ba.setAtWar(true);
    }

    public static void signAlliance(String a, String b) {
        DiplomaticRelation ab = getRelation(a, b);
        DiplomaticRelation ba = getRelation(b, a);

        ab.setType(RelationType.ALLY);
        ba.setType(RelationType.ALLY);

        ab.setAlliance(true);
        ba.setAlliance(true);
    }

    public static void changeOpinion(
            String a,
            String b,
            int delta
    ) {
        DiplomaticRelation ab = getRelation(a, b);
        ab.setOpinion(
                Math.max(-100,
                        Math.min(100,
                                ab.getOpinion() + delta))
        );
    }
}
