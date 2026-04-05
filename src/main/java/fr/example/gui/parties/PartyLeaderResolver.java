package fr.example.gui.parties;

import fr.example.characters.CharacterData;
import fr.example.characters.CharacterRegistry;

import java.util.Comparator;

public final class PartyLeaderResolver {

    private PartyLeaderResolver() {}

    /**
     * Règle :
     * 1) perso du parti avec rôle "party_leader"
     * 2) sinon perso du parti le + populaire
     * 3) sinon null
     */
    public static CharacterData findLeader(String countryId, String partyId) {

        if (countryId == null || partyId == null) return null;

        // 1) party_leader
        for (CharacterData c : CharacterRegistry.getForCountry(countryId)) {
            if (c == null) continue;
            if (partyId.equals(c.getParty())
                    && c.getRoles() != null
                    && c.getRoles().contains("party_leader")) {
                return c;
            }
        }

        // 2) fallback popularité
        return CharacterRegistry.getForCountry(countryId).stream()
                .filter(c -> c != null && partyId.equals(c.getParty()))
                .max(Comparator.comparingDouble(CharacterData::getPopularity))
                .orElse(null);
    }
}
