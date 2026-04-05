package fr.example.gui.parties;

import fr.example.GameContext;
import fr.example.characters.CharacterData;
import fr.example.characters.CharacterRegistry;
import fr.example.characters.CharacterRoleKeys;
import fr.example.conditions.context.PartyContext;
import fr.example.game.country.CountryRuntime;
import fr.example.gui.GuiContext;
import fr.example.gui.GuiManager;
import fr.example.map.country.CountryData;
import fr.example.parties.Party;
import fr.example.parties.PartyLeaderService;
import fr.example.parties.PartyRegistry;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class PartiesGuiController {

    private static final String UNKNOWN_NAME = "unknown";
    private static final String UNKNOWN_PORTRAIT = "textures/characters/Portrait_Unknown.png";

    private static final String MEMBERS_BASE = "party_view.members.";

    private static String selectedPartyId;
    private static int lastMembersCount = 0;

    private PartiesGuiController() {}

    public static void openParty(String partyId) {
        if (partyId == null || partyId.isBlank()) return;

        Party p = PartyRegistry.get(partyId);
        if (p == null) {
            System.err.println("[PARTIES][GUI] Unknown partyId=" + partyId);
            return;
        }

        selectedPartyId = partyId.trim();

        GuiManager.openTab("parties");
        GuiContext.set("party_view.members.scrollY", "0");

        injectPartyView();

        System.out.println("[PARTIES][GUI] openTab parties (selected=" + selectedPartyId + ")");
    }

    public static void update() {
        if (selectedPartyId != null && !selectedPartyId.isBlank()) {
            injectPartyView();
        }
    }

    public static String getSelectedPartyId() {
        return selectedPartyId;
    }

    private static void injectPartyView() {

        String partyId = selectedPartyId;
        if (partyId == null || partyId.isBlank()) {
            clearMembers(MEMBERS_BASE);
            GuiContext.set("party_view.members.scrollY", "0");
            return;
        }

        Party p = PartyRegistry.get(partyId);
        if (p == null) {
            clearMembers(MEMBERS_BASE);
            GuiContext.set("party_view.members.scrollY", "0");
            return;
        }

        CountryRuntime country = GameContext.getPlayerCountryOrNull();
        PartyContext pctx = (country != null) ? country.getPartyContext() : null;

        GuiContext.set("party_view.name", p.getId());
        GuiContext.set("party_view.long", p.getId() + "_long");

        GuiContext.set("party_view.icon",
                (p.getIcon() != null && !p.getIcon().isBlank()) ? p.getIcon() : "");

        GuiContext.set("party_view.ideology",
                (p.getIdeology() != null && !p.getIdeology().isBlank()) ? p.getIdeology() : "unknown");

        String legal = "unknown";
        if (pctx != null) {
            legal = pctx.isLegal(partyId) ? "legal" : "illegal";
        }
        GuiContext.set("party_view.legal", legal);

        String support = "0%";
        String force = "0%";
        if (pctx != null) {
            Map<String, Integer> pub = pctx.getPublicSupportRaw();
            Map<String, Integer> pol = pctx.getPoliticalForceRaw();
            support = pub.getOrDefault(partyId, 0) + "%";
            force = pol.getOrDefault(partyId, 0) + "%";
        }
        GuiContext.set("party_view.support", support);
        GuiContext.set("party_view.force", force);

        CharacterData leader = resolvePartyLeader(country, partyId);
        if (leader != null) {
            GuiContext.set("party_view.leader_name", safe(leader.getName()));

            String portrait = leader.getPortraitTexture();
            GuiContext.set("party_view.leader_portrait",
                    (portrait != null && !portrait.isBlank()) ? portrait : UNKNOWN_PORTRAIT);

            String roles = (leader.getRoles() == null) ? "" : String.join(", ", leader.getRoles());
            GuiContext.set("party_view.leader_roles", roles);
        } else {
            GuiContext.set("party_view.leader_name", UNKNOWN_NAME);
            GuiContext.set("party_view.leader_portrait", UNKNOWN_PORTRAIT);
            GuiContext.set("party_view.leader_roles", "");
        }

        List<CharacterData> members = findPartyMembers(country, partyId);
        injectMembers(MEMBERS_BASE, members);
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    /**
     * ✅ RÈGLES COS WM :
     * - si aucun membre du parti recruté dans le pays => créer un leader générique
     * - si membres existent mais aucun party_leader => leader = premier membre (ordre JSON du pays)
     */
    private static CharacterData resolvePartyLeader(CountryRuntime country, String partyId) {

        if (country == null || partyId == null || partyId.isBlank()) return null;

        CountryData data = country.getData();
        if (data == null || data.getId() == null || data.getId().isBlank()) return null;

        String countryId = data.getId();
        String cultureId = data.getCulture();

        return PartyLeaderService.getOrCreateLeader(countryId, partyId, cultureId);
    }

    private static List<CharacterData> findPartyMembers(CountryRuntime country, String partyId) {
        List<CharacterData> out = new ArrayList<>();

        if (country == null || partyId == null || partyId.isBlank()) return out;

        CountryData data = country.getData();
        if (data == null || data.getId() == null || data.getId().isBlank()) return out;

        String countryId = data.getId();
        String wanted = partyId.trim();

        try {
            for (CharacterData c : CharacterRegistry.getForCountry(countryId)) {
                if (c == null) continue;

                String cp = c.getParty();
                if (cp == null || cp.isBlank()) continue;

                if (wanted.equalsIgnoreCase(cp.trim())) {
                    out.add(c);
                }
            }
        } catch (Throwable ignored) {}

        out.sort(Comparator
                .comparing((CharacterData c) -> !hasRole(c, CharacterRoleKeys.PARTY_LEADER))
                .thenComparing(Comparator.comparingDouble(PartiesGuiController::safePopularity).reversed())
                .thenComparing(c -> safe(c.getName()), String.CASE_INSENSITIVE_ORDER)
        );

        return out;
    }

    private static void injectMembers(String base, List<CharacterData> members) {
        clearMembers(base);

        if (members == null) members = List.of();

        GuiContext.set(base + "count", String.valueOf(members.size()));
        GuiContext.set("party_view.members.scrollY", "0");

        for (int i = 0; i < members.size(); i++) {
            CharacterData c = members.get(i);
            if (c == null) continue;

            GuiContext.set(base + i + ".id", safe(c.getId()));
            GuiContext.set(base + i + ".name", safe(c.getName()));
            GuiContext.set(base + i + ".roles", resolveRolesLabel(c));
            GuiContext.set(base + i + ".popularity", formatPopularity(c));
            GuiContext.set(base + i + ".party", safe(c.getParty()));

            String portrait = c.getPortraitTexture();
            GuiContext.set(base + i + ".portrait",
                    (portrait != null && !portrait.isBlank()) ? portrait : UNKNOWN_PORTRAIT);

            boolean isLeader = hasRole(c, CharacterRoleKeys.PARTY_LEADER);
            GuiContext.set(base + i + ".is_party_leader", isLeader ? "yes" : "no");
            GuiContext.set(base + i + ".leader_label", isLeader ? "Chef du parti" : "");
        }

        lastMembersCount = members.size();
    }

    private static void clearMembers(String base) {
        for (int i = 0; i < lastMembersCount; i++) {
            GuiContext.set(base + i + ".id", "");
            GuiContext.set(base + i + ".name", "");
            GuiContext.set(base + i + ".roles", "");
            GuiContext.set(base + i + ".popularity", "");
            GuiContext.set(base + i + ".party", "");
            GuiContext.set(base + i + ".portrait", UNKNOWN_PORTRAIT);
            GuiContext.set(base + i + ".is_party_leader", "no");
            GuiContext.set(base + i + ".leader_label", "");
        }
        GuiContext.set(base + "count", "0");
        lastMembersCount = 0;
    }

    private static boolean hasRole(CharacterData c, String wantedRole) {
        if (c == null || wantedRole == null || wantedRole.isBlank()) return false;

        try {
            List<String> roles = c.getRoles();
            if (roles == null) return false;

            for (String role : roles) {
                if (role == null) continue;
                if (wantedRole.equalsIgnoreCase(role.trim())) {
                    return true;
                }
            }
        } catch (Throwable ignored) {}

        return false;
    }

    private static String resolveRolesLabel(CharacterData c) {
        if (c == null) return "";

        try {
            List<String> roles = c.getRoles();
            if (roles == null || roles.isEmpty()) return "";
            return String.join(", ", roles);
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static double safePopularity(CharacterData c) {
        try {
            return c == null ? 0.0 : c.getPopularity();
        } catch (Throwable ignored) {
            return 0.0;
        }
    }

    private static String formatPopularity(CharacterData c) {
        int v = (int) Math.round(safePopularity(c));
        return v + "%";
    }
}