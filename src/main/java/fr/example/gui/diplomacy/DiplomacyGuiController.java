package fr.example.gui.diplomacy;

import fr.example.characters.CharacterData;
import fr.example.characters.CharacterRegistry;
import fr.example.conditions.context.PartyContext;
import fr.example.diplomacy.DiplomacyCharacterResolver;
import fr.example.diplomacy.DiplomacyContext;
import fr.example.diplomacy.DiplomacyPartyContextLoader;
import fr.example.gui.GuiContext;
import fr.example.map.country.CountryData;
import fr.example.map.country.CountryService;
import fr.example.parties.Party;
import fr.example.parties.PartyRegistry;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class DiplomacyGuiController {

    private static final String UNKNOWN_PORTRAIT =
            "textures/characters/Portrait_Unknown.png";

    private static final String DEFAULT_HEAD_OFFICE =
            "textures/offices/presidential_office.png";

    private static final String DEFAULT_SECOND_OFFICE =
            "textures/offices/prime_minister_office.png";

    private static final String DEFAULT_PARTY_SLOT_BG =
            "textures/gui/party_slot.png";

    private static final Map<String, CharacterData> PREVIEW_GENERICS =
            new HashMap<>();

    private DiplomacyGuiController() {}

    public static void update() {

        if (!DiplomacyContext.hasTargetCountry()) {
            clear();
            GuiContext.setObject("diplo.party_ctx", null);
            clearPartyLists();
            return;
        }

        String countryId = DiplomacyContext.getTargetCountryId();
        if (countryId == null || countryId.isBlank()) {
            clear();
            GuiContext.setObject("diplo.party_ctx", null);
            clearPartyLists();
            return;
        }

        // ✅ requis pour les clics droits portraits dans diplomacy.gui
        GuiContext.set("diplo_country_id", countryId);

        GuiContext.set("diplo_target_country", countryId);

        ensureCountryCharacters(countryId);

        CountryData cd = null;
        try {
            cd = CountryService.getById(countryId);
        } catch (Throwable ignored) {}

        injectLeaders(cd, countryId);

        GuiContext.set("diplo_country_name", cd != null ? safe(cd.getName()) : "");
        GuiContext.set("diplo_relation", safe(DiplomacyContext.getRelationString()));
        GuiContext.set("diplo_opinion", String.valueOf(DiplomacyContext.getOpinion()));

        PartyContext pc = DiplomacyPartyContextLoader.loadForCountry(countryId);
        GuiContext.setObject("diplo.party_ctx", pc);

        injectPartyLists(pc);
    }

    private static void injectLeaders(CountryData cd, String countryId) {
        if (cd == null) {
            GuiContext.set("diplo_head_name", "");
            GuiContext.set("diplo_head_portrait", UNKNOWN_PORTRAIT);
            GuiContext.set("diplo_head_office_picture", DEFAULT_HEAD_OFFICE);
            GuiContext.set("diplo_head_role_key", "president");

            GuiContext.set("diplo_second_name", "");
            GuiContext.set("diplo_second_portrait", UNKNOWN_PORTRAIT);
            GuiContext.set("diplo_second_office_picture", DEFAULT_SECOND_OFFICE);
            GuiContext.set("diplo_second_role_key", "pm");
            return;
        }

        CharacterData monarch = findExisting(cd, countryId, "monarch");
        CharacterData president = findExisting(cd, countryId, "president");
        CharacterData dictator = findExisting(cd, countryId, "dictator");
        CharacterData generalSecretary = findExisting(cd, countryId, "general_secretary");
        CharacterData cardinal = findExisting(cd, countryId, "cardinal");
        CharacterData representant = findExisting(cd, countryId, "representant");

        CharacterData pm = findExistingAny(cd, countryId, "pm", "prime_minister", "head_of_government");
        CharacterData heir = findExisting(cd, countryId, "heir");

        CharacterData head = null;
        String headRole = null;

        if (monarch != null) {
            head = monarch;
            headRole = "monarch";
        } else if (president != null) {
            head = president;
            headRole = "president";
        } else if (dictator != null) {
            head = dictator;
            headRole = "dictator";
        } else if (generalSecretary != null) {
            head = generalSecretary;
            headRole = "general_secretary";
        } else if (cardinal != null) {
            head = cardinal;
            headRole = "cardinal";
        } else if (representant != null) {
            head = representant;
            headRole = "representant";
        }

        if (head == null) {
            head = getStablePreviewGeneric(cd, "president");
            headRole = "president";
        }

        CharacterData second = null;
        String secondRole = null;

        if (pm != null) {
            second = pm;
            secondRole = "pm";
        } else if ("monarch".equals(headRole)) {
            if (heir != null) {
                second = heir;
                secondRole = "heir";
            } else {
                second = getStablePreviewGeneric(cd, "heir");
                secondRole = "heir";
            }
        } else {
            second = getStablePreviewGeneric(cd, "pm");
            secondRole = "pm";
        }

        injectCharacter(head, "diplo_head_name", "diplo_head_portrait");
        injectCharacter(second, "diplo_second_name", "diplo_second_portrait");

        GuiContext.set("diplo_head_office_picture", resolveHeadOfficePicture(headRole));
        GuiContext.set("diplo_second_office_picture", resolveSecondOfficePicture(secondRole));

        // ✅ requis pour les clics droits portraits
        GuiContext.set("diplo_head_role_key", safe(headRole));
        GuiContext.set("diplo_second_role_key", safe(secondRole));
    }

    private static void injectPartyLists(PartyContext ctx) {
        clearPartyLists();

        if (ctx == null) {
            return;
        }

        List<String> orderedPartyIds = getOrderedPartyIdsByPosition(ctx);

        int legalIndex = 0;
        int illegalIndex = 0;

        Map<String, Integer> publicSupport = ctx.getPublicSupportRaw();
        Map<String, Integer> politicalForce = ctx.getPoliticalForceRaw();

        for (String partyId : orderedPartyIds) {
            if (partyId == null || partyId.isBlank()) continue;

            Party party = PartyRegistry.get(partyId);
            if (party == null) continue;

            boolean legal = ctx.isLegal(partyId);

            String prefix = legal
                    ? "diplo.politics.legal." + legalIndex++
                    : "diplo.politics.illegal." + illegalIndex++;

            GuiContext.set(prefix + ".id", party.getId());
            GuiContext.set(prefix + ".party_name", party.getId());
            GuiContext.set(prefix + ".slot_background", DEFAULT_PARTY_SLOT_BG);

            String color = party.getColor();
            if (color != null && !color.isBlank()) {
                GuiContext.set(prefix + ".color", color);
            }

            GuiContext.set(prefix + ".support",
                    publicSupport.getOrDefault(partyId, 0) + "%");

            GuiContext.set(prefix + ".force",
                    politicalForce.getOrDefault(partyId, 0) + "%");
        }

        GuiContext.set("diplo.politics.legal.count", String.valueOf(legalIndex));
        GuiContext.set("diplo.politics.illegal.count", String.valueOf(illegalIndex));
    }

    private static void clearPartyLists() {
        GuiContext.clearPrefix("diplo.politics.legal.");
        GuiContext.clearPrefix("diplo.politics.illegal.");
        GuiContext.set("diplo.politics.legal.count", "0");
        GuiContext.set("diplo.politics.illegal.count", "0");
    }

    private static List<String> getOrderedPartyIdsByPosition(PartyContext ctx) {
        Map<String, Integer> publicSupport = ctx.getPublicSupportRaw();

        List<Party> parties = new ArrayList<>();
        for (String id : publicSupport.keySet()) {
            Party p = PartyRegistry.get(id);
            if (p != null) parties.add(p);
        }

        parties.sort((a, b) -> {
            int pa = getPositionSafe(a);
            int pb = getPositionSafe(b);
            if (pa != pb) return Integer.compare(pa, pb);
            return safe(a.getId()).compareToIgnoreCase(safe(b.getId()));
        });

        List<String> out = new ArrayList<>();
        for (Party p : parties) {
            out.add(p.getId());
        }
        return out;
    }

    private static int getPositionSafe(Party p) {
        if (p == null) return 0;
        try {
            return p.getPosition();
        } catch (Throwable t) {
            return 0;
        }
    }

    private static CharacterData findExisting(CountryData cd, String countryId, String role) {
        CharacterData c = null;

        try {
            c = CharacterRegistry.getSingleForRole(countryId, role);
        } catch (Throwable ignored) {}

        if (c != null) return c;

        return DiplomacyCharacterResolver.findFirstByRole(cd, role);
    }

    private static CharacterData findExistingAny(CountryData cd, String countryId, String... roles) {
        CharacterData c = null;

        try {
            if (roles != null) {
                for (String role : roles) {
                    if (role == null || role.isBlank()) continue;
                    c = CharacterRegistry.getSingleForRole(countryId, role);
                    if (c != null) return c;
                }
            }
        } catch (Throwable ignored) {}

        return DiplomacyCharacterResolver.findFirstByAnyRole(cd, roles);
    }

    private static CharacterData getStablePreviewGeneric(CountryData cd, String role) {
        if (cd == null || role == null || role.isBlank()) return null;

        String key = cd.getId() + "::" + role;
        CharacterData cached = PREVIEW_GENERICS.get(key);
        if (cached != null) return cached;

        CharacterData created = DiplomacyCharacterResolver.generatePreviewGeneric(cd, role);
        if (created != null) {
            PREVIEW_GENERICS.put(key, created);
        }
        return created;
    }

    private static void injectCharacter(CharacterData c, String nameKey, String portraitKey) {
        if (c != null) {
            GuiContext.set(nameKey, safe(c.getName()));
            String p = c.getPortraitTexture();
            GuiContext.set(portraitKey, (p != null && !p.isBlank()) ? p : UNKNOWN_PORTRAIT);
        } else {
            GuiContext.set(nameKey, "");
            GuiContext.set(portraitKey, UNKNOWN_PORTRAIT);
        }
    }

    private static String resolveHeadOfficePicture(String role) {
        if (role == null || role.isBlank()) return DEFAULT_HEAD_OFFICE;

        return switch (role) {
            case "monarch" -> "textures/offices/monarch_office.png";
            case "president" -> "textures/offices/presidential_office.png";
            case "dictator" -> "textures/offices/dictator_office.png";
            case "general_secretary" -> "textures/offices/general_secretary_office.png";
            case "cardinal" -> "textures/offices/cardinal_office.png";
            case "representant" -> "textures/offices/representant_office.png";
            default -> DEFAULT_HEAD_OFFICE;
        };
    }

    private static String resolveSecondOfficePicture(String role) {
        if (role == null || role.isBlank()) return DEFAULT_SECOND_OFFICE;

        return switch (role) {
            case "pm" -> "textures/offices/prime_minister_office.png";
            case "heir" -> "textures/offices/heir_office.png";
            default -> DEFAULT_SECOND_OFFICE;
        };
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    private static void clear() {
        GuiContext.set("diplo_target_country", "");
        GuiContext.set("diplo_country_id", "");

        GuiContext.set("diplo_head_name", "");
        GuiContext.set("diplo_head_portrait", "");
        GuiContext.set("diplo_head_office_picture", DEFAULT_HEAD_OFFICE);
        GuiContext.set("diplo_head_role_key", "president");

        GuiContext.set("diplo_second_name", "");
        GuiContext.set("diplo_second_portrait", "");
        GuiContext.set("diplo_second_office_picture", DEFAULT_SECOND_OFFICE);
        GuiContext.set("diplo_second_role_key", "pm");

        GuiContext.set("diplo_country_name", "");
        GuiContext.set("diplo_relation", "");
        GuiContext.set("diplo_opinion", "");

        clearPartyLists();
    }

    private static void ensureCountryCharacters(String countryId) {

        try {
            CharacterData pres = CharacterRegistry.getSingleForRole(countryId, "president");
            CharacterData pm   = CharacterRegistry.getSingleForRole(countryId, "pm");
            CharacterData monarch = CharacterRegistry.getSingleForRole(countryId, "monarch");
            if (pres != null || pm != null || monarch != null) return;
        } catch (Throwable ignored) {}

        CountryData cd = null;
        try { cd = CountryService.getById(countryId); } catch (Throwable ignored) {}

        try {
            Class<?> svc = Class.forName("fr.example.characters.CharacterAssignmentService");

            String[] methodNames = new String[] {
                    "initForCountry",
                    "ensureForCountry",
                    "bootstrapForCountry",
                    "generateGeneric",
                    "generateGenericForCountry",
                    "initCountry"
            };

            for (String mn : methodNames) {
                for (Method m : svc.getMethods()) {
                    if (!m.getName().equals(mn)) continue;

                    Class<?>[] p = m.getParameterTypes();

                    if (p.length == 1 && p[0] == String.class) {
                        m.invoke(null, countryId);
                        if (hasLeadersNow(countryId)) return;
                    }

                    if (p.length == 1 && cd != null && p[0].isInstance(cd)) {
                        m.invoke(null, cd);
                        if (hasLeadersNow(countryId)) return;
                    }

                    if (p.length == 2 && p[0] == String.class && (p[1] == boolean.class || p[1] == Boolean.class)) {
                        m.invoke(null, countryId, Boolean.TRUE);
                        if (hasLeadersNow(countryId)) return;
                    }

                    if (p.length == 2 && cd != null && p[0].isInstance(cd)
                            && (p[1] == boolean.class || p[1] == Boolean.class)) {
                        m.invoke(null, cd, Boolean.TRUE);
                        if (hasLeadersNow(countryId)) return;
                    }
                }
            }

        } catch (Throwable ignored) {
            // fallback JSON / génériques stables gérera l'affichage
        }
    }

    private static boolean hasLeadersNow(String countryId) {
        try {
            return CharacterRegistry.getSingleForRole(countryId, "president") != null
                    || CharacterRegistry.getSingleForRole(countryId, "pm") != null
                    || CharacterRegistry.getSingleForRole(countryId, "monarch") != null
                    || CharacterRegistry.getSingleForRole(countryId, "dictator") != null
                    || CharacterRegistry.getSingleForRole(countryId, "general_secretary") != null
                    || CharacterRegistry.getSingleForRole(countryId, "cardinal") != null
                    || CharacterRegistry.getSingleForRole(countryId, "representant") != null;
        } catch (Throwable t) {
            return false;
        }
    }
}