package fr.example.parties;

import fr.example.characters.CharacterData;
import fr.example.characters.CharacterRegistry;
import fr.example.characters.GenericCharacterFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * PartyLeaderService
 *
 * Règles :
 * - si aucun membre du parti n'est recruté dans le pays => créer un leader générique
 * - si membres existent mais aucun party_leader => leader = premier membre (ordre JSON) recruté
 */
public final class PartyLeaderService {

    private PartyLeaderService() {}

    /**
     * @param countryId id du pays
     * @param partyId   id du parti
     * @param cultureId culture du pays (pour générer un générique cohérent), peut être null
     */
    public static CharacterData getOrCreateLeader(
            String countryId,
            String partyId,
            String cultureId
    ) {
        if (countryId == null || countryId.isBlank()) return null;
        if (partyId == null || partyId.isBlank()) return null;

        // 1) membres recrutés du pays appartenant à ce parti (ordre insertion = ordre JSON)
        List<CharacterData> members =
                getRecruitedMembersOfParty(countryId, partyId);

        // 2) si aucun membre => leader générique
        if (members.isEmpty()) {
            CharacterData gen = GenericCharacterFactory.generatePartyLeader(
                    partyId,
                    cultureId,
                    "MALE",
                    50
            );

            // IMPORTANT : on register pour ce pays runtime
            CharacterRegistry.register(countryId, gen);
            return gen;
        }

        // 3) si un vrai party_leader existe => le renvoyer (priorité)
        for (CharacterData c : members) {
            if (c.getRoles() != null && c.getRoles().contains("party_leader")) {
                return c;
            }
        }

        // 4) sinon => premier membre "marqué dans le json" ET recruté
        return members.get(0);
    }

    private static List<CharacterData> getRecruitedMembersOfParty(
            String countryId,
            String partyId
    ) {
        List<CharacterData> out = new ArrayList<>();

        for (CharacterData c : CharacterRegistry.getForCountry(countryId)) {
            if (c == null) continue;

            String p = c.getParty();
            if (p == null || p.isBlank()) continue;

            if (p.equalsIgnoreCase(partyId)) {
                out.add(c);
            }
        }

        return out;
    }
}