package fr.example.gui.politics;

import fr.example.parties.Party;
import fr.example.parties.PartyRegistry;

public final class PartyColorResolver {

    private static final int FALLBACK = 0xFFFFFFFF; // blanc

    private PartyColorResolver() {}

    public static int resolveARGB(String partyId) {

        Party p = PartyRegistry.get(partyId);
        if (p == null || p.getColor() == null) {
            return FALLBACK;
        }

        try {
            return (int) Long.parseLong(
                    p.getColor().replace("#", ""),
                    16
            ) | 0xFF000000;
        } catch (Exception e) {
            return FALLBACK;
        }
    }
}
