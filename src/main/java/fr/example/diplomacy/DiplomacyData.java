package fr.example.diplomacy;

import java.util.HashMap;
import java.util.Map;

public class DiplomacyData {

    private final String countryId;
    private final Map<String, DiplomaticRelation> relations =
            new HashMap<>();

    public DiplomacyData(String countryId) {
        this.countryId = countryId;
    }

    public DiplomaticRelation getOrCreateRelation(String otherCountry) {
        return relations.computeIfAbsent(
                otherCountry,
                id -> new DiplomaticRelation(countryId, id)
        );
    }
}
