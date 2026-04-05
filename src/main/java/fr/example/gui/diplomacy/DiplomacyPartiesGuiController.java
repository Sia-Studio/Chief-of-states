package fr.example.gui.diplomacy;

import fr.example.characters.CharacterAssignmentService;
import fr.example.characters.CharacterData;
import fr.example.characters.CharacterRegistry;
import fr.example.characters.CharacterRoleKeys;
import fr.example.conditions.context.PartyContext;
import fr.example.diplomacy.DiplomacyContext;
import fr.example.diplomacy.DiplomacyPartyContextLoader;
import fr.example.gui.GuiContext;
import fr.example.map.country.CountryData;
import fr.example.map.country.CountryService;
import fr.example.parties.Party;
import fr.example.parties.PartyRegistry;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

public final class DiplomacyPartiesGuiController {

    private static final String UNKNOWN_NAME = "";
    private static final String UNKNOWN_PORTRAIT = "textures/characters/Portrait_Unknown.png";

    private static final String MEMBERS_BASE = "diplo_party_view.members.";

    private static String selectedPartyId;
    private static int lastMembersCount = 0;

    private DiplomacyPartiesGuiController() {}

    public static void openParty(String partyId) {
        if (partyId == null || partyId.isBlank()) return;

        selectedPartyId = partyId.trim();
        GuiContext.set("diplo_party_view.party_id", selectedPartyId);
        GuiContext.set("diplo_party_view.members.scrollY", "0");

        refreshCurrent();
    }

    public static void refreshCurrent() {
        String countryId = DiplomacyContext.getTargetCountryId();
        String partyId = selectedPartyId;

        if (countryId == null || countryId.isBlank() || partyId == null || partyId.isBlank()) {
            clear();
            return;
        }

        Party party = PartyRegistry.get(partyId);
        if (party == null) {
            clear();
            return;
        }

        ensureCountryPartyCharacters(countryId);

        PartyContext ctx = DiplomacyPartyContextLoader.loadForCountry(countryId);
        if (ctx == null) {
            ctx = new PartyContext();
            ctx.reset();
        }

        GuiContext.set("diplo_party_view.party_id", partyId);
        GuiContext.set("diplo_party_view.long", resolvePartyLongLabel(party));
        GuiContext.set("diplo_party_view.icon", safe(resolvePartyIcon(party)));
        GuiContext.set("diplo_party_view.ideology", resolvePartyIdeologyLabel(party));
        GuiContext.set("diplo_party_view.legal", ctx.isLegal(partyId) ? "legal" : "illegal");
        GuiContext.set("diplo_party_view.support", ctx.getPublicSupport(partyId) + "%");
        GuiContext.set("diplo_party_view.force", ctx.getPoliticalForce(partyId) + "%");

        List<CharacterData> members = findPartyMembers(countryId, partyId);
        injectMembers(MEMBERS_BASE, members);

        CharacterData leader = findLeaderFromMembers(members);

        if (leader != null) {
            GuiContext.set("diplo_party_view.leader_name", safeOr(leader.getName(), UNKNOWN_NAME));
            GuiContext.set("diplo_party_view.leader_roles", resolveRolesLabel(leader));

            String portrait = leader.getPortraitTexture();
            GuiContext.set(
                    "diplo_party_view.leader_portrait",
                    (portrait != null && !portrait.isBlank()) ? portrait : UNKNOWN_PORTRAIT
            );
        } else {
            GuiContext.set("diplo_party_view.leader_name", UNKNOWN_NAME);
            GuiContext.set("diplo_party_view.leader_roles", "");
            GuiContext.set("diplo_party_view.leader_portrait", UNKNOWN_PORTRAIT);
        }
    }

    public static String getSelectedPartyId() {
        return selectedPartyId;
    }

    public static void clear() {
        selectedPartyId = null;

        GuiContext.set("diplo_party_view.party_id", "");
        GuiContext.set("diplo_party_view.long", "");
        GuiContext.set("diplo_party_view.icon", "");
        GuiContext.set("diplo_party_view.ideology", "");
        GuiContext.set("diplo_party_view.legal", "");
        GuiContext.set("diplo_party_view.support", "");
        GuiContext.set("diplo_party_view.force", "");
        GuiContext.set("diplo_party_view.leader_name", "");
        GuiContext.set("diplo_party_view.leader_roles", "");
        GuiContext.set("diplo_party_view.leader_portrait", UNKNOWN_PORTRAIT);
        GuiContext.set("diplo_party_view.members.scrollY", "0");

        clearMembers(MEMBERS_BASE);
    }

    private static String resolvePartyLongLabel(Party party) {
        if (party == null) return "";
        String id = party.getId();
        return id == null ? "" : id;
    }

    private static String resolvePartyIcon(Party party) {
        if (party == null) return "";
        try {
            String icon = party.getIcon();
            return icon == null ? "" : icon;
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static String resolvePartyIdeologyLabel(Party party) {
        if (party == null) return "";

        String ideology = party.getIdeology();
        if (ideology != null && !ideology.isBlank()) {
            return ideology;
        }

        try {
            List<String> ids = party.getIdeologies();
            if (ids != null && !ids.isEmpty()) {
                return String.join(", ", ids);
            }
        } catch (Throwable ignored) {}

        return "";
    }

    private static void ensureCountryPartyCharacters(String countryId) {
        if (countryId == null || countryId.isBlank()) return;

        try {
            Collection<CharacterData> existing = CharacterRegistry.getForCountry(countryId);
            if (existing != null && !existing.isEmpty()) {
                return;
            }
        } catch (Throwable ignored) {}

        try {
            CountryData cd = CountryService.getById(countryId);
            if (cd != null) {
                CharacterAssignmentService.initForCountry(cd);
            }
        } catch (Throwable ignored) {}
    }

    private static List<CharacterData> findPartyMembers(String countryId, String partyId) {
        List<CharacterData> out = new ArrayList<>();

        if (countryId == null || countryId.isBlank()) return out;
        if (partyId == null || partyId.isBlank()) return out;

        String wanted = partyId.trim();

        try {
            Collection<CharacterData> chars = CharacterRegistry.getForCountry(countryId);
            if (chars != null) {
                for (CharacterData c : chars) {
                    if (c == null) continue;

                    String cp = c.getParty();
                    if (cp == null || cp.isBlank()) continue;

                    if (wanted.equalsIgnoreCase(cp.trim())) {
                        out.add(c);
                    }
                }
            }
        } catch (Throwable ignored) {}

        out.sort(Comparator
                .comparing((CharacterData c) -> !hasRole(c, CharacterRoleKeys.PARTY_LEADER))
                .thenComparing(Comparator.comparingDouble(DiplomacyPartiesGuiController::safePopularity).reversed())
                .thenComparing(c -> safeOr(c.getName(), ""), String.CASE_INSENSITIVE_ORDER)
        );

        return out;
    }

    private static CharacterData findLeaderFromMembers(List<CharacterData> members) {
        if (members == null || members.isEmpty()) return null;

        for (CharacterData c : members) {
            if (hasRole(c, CharacterRoleKeys.PARTY_LEADER)) {
                return c;
            }
        }

        return members.get(0);
    }

    private static void injectMembers(String base, List<CharacterData> members) {
        clearMembers(base);

        if (members == null) members = List.of();

        GuiContext.set(base + "count", String.valueOf(members.size()));

        for (int i = 0; i < members.size(); i++) {
            CharacterData c = members.get(i);
            if (c == null) continue;

            GuiContext.set(base + i + ".id", safe(c.getId()));
            GuiContext.set(base + i + ".name", safeOr(c.getName(), UNKNOWN_NAME));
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

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    private static String safeOr(String s, String def) {
        if (s == null) return def;
        String t = s.trim();
        return t.isEmpty() ? def : t;
    }
}