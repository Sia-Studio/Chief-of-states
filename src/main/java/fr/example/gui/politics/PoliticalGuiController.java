package fr.example.gui.politics;

import fr.example.GameContext;
import fr.example.characters.CharacterData;
import fr.example.characters.CharacterRegistry;
import fr.example.conditions.context.PartyContext;
import fr.example.diplomacy.DiplomacyCharacterResolver;
import fr.example.game.country.CountryRuntime;
import fr.example.government.GovernmentModel;
import fr.example.gui.GuiContext;
import fr.example.gui.elements.data.GuiDonutDataset;
import fr.example.map.country.CountryData;
import fr.example.map.country.CountryService;
import fr.example.parties.Party;
import fr.example.parties.PartyRegistry;
import fr.example.title.ResolvedTitleSet;
import fr.example.title.TitleService;

import java.lang.reflect.Method;
import java.util.*;

public final class PoliticalGuiController {

    private static final String UNKNOWN_NAME = "&common.unknown";
    private static final String UNKNOWN_PORTRAIT = "textures/characters/Portrait_Unknown.png";

    private static final String DEFAULT_HEAD_OFFICE =
            "textures/offices/presidential_office.png";

    private static final String DEFAULT_SECOND_OFFICE =
            "textures/offices/prime_minister_office.png";

    private static final String DEFAULT_PARTY_SLOT_BG = "textures/gui/party_slot.png";
    private static final String RULING_PARTY_SLOT_BG = "textures/gui/ruling_slot.png";
    private static final String COALITION_PARTY_SLOT_BG = "textures/gui/coalition_slot.png";

    private static final Map<String, CharacterData> PREVIEW_GENERICS =
            new HashMap<>();

    private PoliticalGuiController() {}

    // =================================================
    // UPDATE
    // =================================================
    public static void update() {

        CountryRuntime country = GameContext.getPlayerCountryOrNull();
        if (country == null) return;

        String countryId = country.getId();
        if (countryId == null || countryId.isBlank()) return;

        // ✅ requis pour les actions GUI de clic droit portrait
        GuiContext.set("country_id", countryId);

        ensureCountryCharacters(countryId);

        CountryData cd = null;
        try {
            cd = CountryService.getById(countryId);
        } catch (Throwable ignored) {}

        GovernmentModel gov = buildGovernmentModel(country);
        ResolvedTitleSet titles = resolveTitles(country, gov);

        injectGovernmentName(country, gov, titles);
        injectLeaders(country, cd, countryId, titles);

        PartyContext ctx = country.getPartyContext();
        if (ctx == null) return;

        List<String> orderedPartyIds = getOrderedPartyIdsByPosition(ctx);

        injectPartyList(country, ctx, orderedPartyIds);
        injectPartyDonuts(country, ctx, orderedPartyIds);
    }

    // =================================================
    // GOVERNMENT / TITLES
    // =================================================
    private static GovernmentModel buildGovernmentModel(CountryRuntime country) {
        if (country == null) return null;

        try {
            return new GovernmentModel(
                    country.getGovernmentRepresentation(),
                    country.getGovernmentExecutive(),
                    country.getGovernmentSuffrage(),
                    country.getGovernmentPartySystem()
            );
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static ResolvedTitleSet resolveTitles(CountryRuntime country, GovernmentModel gov) {
        try {
            if (country == null || gov == null) {
                return new ResolvedTitleSet(null, null, null);
            }
            return TitleService.resolveTitles(country, gov);
        } catch (Throwable ignored) {
            return new ResolvedTitleSet(null, null, null);
        }
    }

    private static void injectGovernmentName(
            CountryRuntime country,
            GovernmentModel gov,
            ResolvedTitleSet titles
    ) {
        String regime = null;

        if (titles != null) {
            regime = clean(titles.getGovernmentLocKey());
        }

        if (isBlank(regime) && gov != null) {
            try {
                regime = clean(gov.buildGovernmentNameKey());
            } catch (Throwable ignored) {}
        }

        if (isBlank(regime)) {
            regime = "&common.unknown";
        }

        GuiContext.set("policy.gov.name", regime);
        GuiContext.set("policy.gov.name_key", regime);
    }

    // =================================================
    // LEADERS
    // =================================================
    private static void injectLeaders(
            CountryRuntime country,
            CountryData cd,
            String countryId,
            ResolvedTitleSet titles
    ) {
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

        if (head == null && cd != null) {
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
            } else if (cd != null) {
                second = getStablePreviewGeneric(cd, "heir");
                secondRole = "heir";
            }
        } else if (cd != null) {
            second = getStablePreviewGeneric(cd, "pm");
            secondRole = "pm";
        }

        injectCharacter(head, "character_head_name", "character_head_portrait");
        injectCharacter(second, "character_pm_name", "character_pm_portrait");

        String headTitle = null;
        String secondTitle = null;

        if (titles != null) {
            headTitle = clean(titles.getRepresentationTitleLocKey());
            secondTitle = clean(titles.getExecutiveTitleLocKey());
        }

        GuiContext.set(
                "character_head_label",
                !isBlank(headTitle) ? headTitle : resolveHeadLabel(headRole)
        );

        GuiContext.set(
                "character_second_label",
                !isBlank(secondTitle) ? secondTitle : resolveSecondLabel(secondRole)
        );

        GuiContext.set("character_head_office_picture", resolveHeadOfficePicture(headRole));
        GuiContext.set("character_second_office_picture", resolveSecondOfficePicture(secondRole));

        // ✅ requis pour les clics droits portraits dans policy.gui
        GuiContext.set("character_head_role_key", safe(headRole, "president"));
        GuiContext.set("character_second_role_key", safe(secondRole, "pm"));

        // ✅ action complète prête à dispatcher
        GuiContext.set(
                "character_head_open_action",
                "character.open." + countryId + "." + safe(headRole, "president")
        );

        GuiContext.set(
                "character_second_open_action",
                "character.open." + countryId + "." + safe(secondRole, "pm")
        );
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
            GuiContext.set(nameKey, safe(c.getName(), UNKNOWN_NAME));
            String p = c.getPortraitTexture();
            GuiContext.set(portraitKey, (p != null && !p.isBlank()) ? p : UNKNOWN_PORTRAIT);
        } else {
            GuiContext.set(nameKey, UNKNOWN_NAME);
            GuiContext.set(portraitKey, UNKNOWN_PORTRAIT);
        }
    }

    private static String resolveHeadLabel(String role) {
        if (role == null || role.isBlank()) return "Chef d'État";

        return switch (role) {
            case "monarch" -> "Monarque";
            case "president" -> "Président";
            case "dictator" -> "Dictateur";
            case "general_secretary" -> "Secrétaire général";
            case "cardinal" -> "Cardinal";
            case "representant" -> "Représentant";
            default -> "Chef d'État";
        };
    }

    private static String resolveSecondLabel(String role) {
        if (role == null || role.isBlank()) return UNKNOWN_NAME;

        return switch (role) {
            case "pm" -> "Chef du gouvernement";
            case "heir" -> "Héritier";
            default -> UNKNOWN_NAME;
        };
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
            // les fallbacks JSON/génériques gèrent l'affichage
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

    // =================================================
    // PARTY LIST
    // =================================================
    private static void injectPartyList(
            CountryRuntime country,
            PartyContext ctx,
            List<String> orderedPartyIds
    ) {

        GuiContext.clearPrefix("politics.legal.");
        GuiContext.clearPrefix("politics.illegal.");

        int legalIndex = 0;
        int illegalIndex = 0;

        Map<String, Integer> publicSupport = ctx.getPublicSupportRaw();
        Map<String, Integer> politicalForceRaw = ctx.getPoliticalForceRaw();

        int limit = resolvePoliticalForcePartyLimit(country);

        List<String> ranked = new ArrayList<>();
        for (String id : orderedPartyIds) {
            if (!ctx.isLegal(id)) continue;
            if (politicalForceRaw.getOrDefault(id, 0) <= 0) continue;
            ranked.add(id);
        }

        ranked.sort((a, b) ->
                Integer.compare(
                        politicalForceRaw.getOrDefault(b, 0),
                        politicalForceRaw.getOrDefault(a, 0)
                )
        );

        List<String> kept = ranked.subList(0, Math.min(limit, ranked.size()));

        int total = kept.stream()
                .mapToInt(id -> politicalForceRaw.getOrDefault(id, 0))
                .sum();

        Map<String, Integer> politicalForce = new HashMap<>();
        if (total > 0) {
            for (String id : kept) {
                int raw = politicalForceRaw.getOrDefault(id, 0);
                int pct = (int) Math.round((raw * 100.0) / total);
                politicalForce.put(id, pct);
            }
        }

        for (String partyId : orderedPartyIds) {

            Party party = PartyRegistry.get(partyId);
            if (party == null) continue;

            boolean legal = ctx.isLegal(partyId);

            String prefix = legal
                    ? "politics.legal." + legalIndex++
                    : "politics.illegal." + illegalIndex++;

            GuiContext.set(prefix + ".id", safe(party.getId(), ""));
            GuiContext.set(prefix + ".party_name", safe(party.getId(), ""));

            int argb = parseColor(party.getColor());
            GuiContext.set(prefix + ".color", String.valueOf(argb));

            GuiContext.set(
                    prefix + ".support",
                    publicSupport.getOrDefault(partyId, 0) + "%"
            );

            int forceValue = politicalForce.getOrDefault(partyId, 0);
            GuiContext.set(prefix + ".force", forceValue + "%");

            String bg = resolvePartySlotBackground(country, partyId);
            GuiContext.set(prefix + ".slot_background", bg);

            String statusTooltip = buildPartyStatusTooltip(country, partyId, legal);
            GuiContext.set(prefix + ".status_tooltip", statusTooltip);
        }

        GuiContext.set("politics.legal.count", String.valueOf(legalIndex));
        GuiContext.set("politics.illegal.count", String.valueOf(illegalIndex));
    }

    private static String resolvePartySlotBackground(CountryRuntime country, String partyId) {
        if (isRulingParty(country, partyId)) {
            return RULING_PARTY_SLOT_BG;
        }
        if (isCoalitionMember(country, partyId)) {
            return COALITION_PARTY_SLOT_BG;
        }
        return DEFAULT_PARTY_SLOT_BG;
    }

    private static String buildPartyStatusTooltip(
            CountryRuntime country,
            String partyId,
            boolean legal
    ) {
        boolean ruling = isRulingParty(country, partyId);
        boolean coalition = isCoalitionMember(country, partyId);

        String legalityLine = legal ? "Parti légal" : "Parti illégal";

        if (ruling) {
            return legalityLine + "\nParti au pouvoir";
        }
        if (coalition) {
            return legalityLine + "\nMembre de la coalition";
        }
        return legalityLine;
    }

    // =================================================
    // DONUTS
    // =================================================
    private static void injectPartyDonuts(
            CountryRuntime country,
            PartyContext ctx,
            List<String> orderedPartyIds
    ) {

        Map<String, Integer> publicSupport = ctx.getPublicSupportRaw();

        List<GuiDonutDataset.Slice> supportSlices = new ArrayList<>();

        for (String id : orderedPartyIds) {
            int v = publicSupport.getOrDefault(id, 0);
            if (v <= 0) continue;

            Party p = PartyRegistry.get(id);
            if (p == null) continue;

            supportSlices.add(new GuiDonutDataset.Slice(
                    id,
                    (float) v,
                    parseColor(p.getColor())
            ));
        }

        GuiContext.setDataset("donut.public_support", new GuiDonutDataset(supportSlices));

        Map<String, Integer> forceRaw = ctx.getPoliticalForceRaw();
        int limit = resolvePoliticalForcePartyLimit(country);

        List<String> ranked = new ArrayList<>();

        for (String id : orderedPartyIds) {
            if (!ctx.isLegal(id)) continue;
            if (forceRaw.getOrDefault(id, 0) <= 0) continue;
            ranked.add(id);
        }

        ranked.sort((a, b) ->
                Integer.compare(
                        forceRaw.getOrDefault(b, 0),
                        forceRaw.getOrDefault(a, 0)
                )
        );

        List<String> kept = ranked.subList(0, Math.min(limit, ranked.size()));

        int total = kept.stream()
                .mapToInt(id -> forceRaw.getOrDefault(id, 0))
                .sum();

        List<GuiDonutDataset.Slice> forceSlices = new ArrayList<>();

        if (total > 0) {
            for (String id : kept) {

                Party p = PartyRegistry.get(id);
                if (p == null) continue;

                float pct = (forceRaw.getOrDefault(id, 0) * 100f) / total;

                forceSlices.add(new GuiDonutDataset.Slice(
                        id,
                        pct,
                        parseColor(p.getColor())
                ));
            }
        }

        GuiContext.setDataset("donut.political_force", new GuiDonutDataset(forceSlices));
    }

    // =================================================
    // COLOR PARSER
    // =================================================
    private static int parseColor(String hex) {

        if (hex == null || hex.isBlank()) return 0xFF888888;

        String s = hex.startsWith("#") ? hex.substring(1) : hex;

        try {
            int rgb = Integer.parseInt(s, 16);
            return 0xFF000000 | rgb;
        } catch (Exception e) {
            return 0xFF888888;
        }
    }

    // =================================================
    // LIMIT
    // =================================================
    private static int resolvePoliticalForcePartyLimit(CountryRuntime country) {

        if (country == null) return Integer.MAX_VALUE;

        String raw = String.valueOf(country.getGovernmentPartySystem()).toLowerCase();

        if (raw.contains("one") || raw.contains("single") || raw.contains("mono")) return 1;
        if (raw.contains("two") || raw.contains("bi")) return 2;
        if (raw.contains("three") || raw.contains("tri")) return 3;

        return Integer.MAX_VALUE;
    }

    // =================================================
    // HELPERS
    // =================================================
    private static List<String> getOrderedPartyIdsByPosition(PartyContext ctx) {

        List<String> ids = new ArrayList<>(ctx.getPublicSupportRaw().keySet());

        ids.sort((a, b) ->
                Integer.compare(
                        PartyRegistry.getPositionSafe(a),
                        PartyRegistry.getPositionSafe(b)
                )
        );

        return ids;
    }

    private static boolean isRulingParty(CountryRuntime country, String partyId) {
        if (country == null || partyId == null || partyId.isBlank()) return false;

        String rulingId = country.getRulingPartyId();
        if (rulingId == null || rulingId.isBlank()) return false;

        return partyId.equalsIgnoreCase(rulingId);
    }

    private static boolean isCoalitionMember(CountryRuntime country, String partyId) {
        if (country == null || partyId == null || partyId.isBlank()) return false;
        return country.isPartyInCoalition(partyId);
    }

    private static String safe(String v, String def) {
        return (v == null || v.isBlank()) ? def : v;
    }

    private static String clean(String s) {
        return s == null ? null : s.trim();
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}