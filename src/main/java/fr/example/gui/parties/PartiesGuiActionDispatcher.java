// file: src/main/java/fr/example/gui/parties/PartiesGuiActionDispatcher.java
package fr.example.gui.parties;

import fr.example.gui.GuiContext;

public final class PartiesGuiActionDispatcher {

    private PartiesGuiActionDispatcher() {}

    public static void handle(String action) {
        if (action == null || action.isBlank()) return;

        String a = action.trim();

        // support anciens alias
        if (a.startsWith("party_open.")) {
            a = "parties.open." + a.substring("party_open.".length());
        }

        // ✅ clic depuis policy list (partyId direct)
        // ex: "politics.party.open.WAN_regalian_party"
        if (a.startsWith("politics.party.open.")) {
            String partyId = a.substring("politics.party.open.".length()).trim();
            if (partyId.isEmpty()) return;

            PartiesGuiController.openParty(partyId);
            return;
        }

        // ✅ clic par index (legal)
        // ex: "politics.legal.open.0"
        if (a.startsWith("politics.legal.open.")) {
            String idx = a.substring("politics.legal.open.".length()).trim();
            String partyId = resolvePartyIdFromIndex("politics.legal.", idx);
            if (partyId == null) return;

            PartiesGuiController.openParty(partyId);
            return;
        }

        // ✅ clic par index (illegal)
        // ex: "politics.illegal.open.0"
        if (a.startsWith("politics.illegal.open.")) {
            String idx = a.substring("politics.illegal.open.".length()).trim();
            String partyId = resolvePartyIdFromIndex("politics.illegal.", idx);
            if (partyId == null) return;

            PartiesGuiController.openParty(partyId);
            return;
        }

        // ex: "parties.open.WAN_regalian_party"
        if (a.startsWith("parties.open.")) {
            String partyId = a.substring("parties.open.".length()).trim();
            if (partyId.isEmpty()) return;

            PartiesGuiController.openParty(partyId);
        }
    }

    private static String resolvePartyIdFromIndex(String base, String idxRaw) {

        if (idxRaw == null || idxRaw.isBlank()) return null;

        int idx;
        try {
            idx = Integer.parseInt(idxRaw);
        } catch (Exception e) {
            return null;
        }

        if (idx < 0) return null;

        String key = base + idx + ".id";
        String partyId = GuiContext.get(key);

        if (partyId == null || partyId.isBlank()) return null;
        return partyId.trim();
    }
}
