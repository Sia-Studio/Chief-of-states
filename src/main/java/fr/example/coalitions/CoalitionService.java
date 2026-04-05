package fr.example.coalitions;

import fr.example.conditions.ConditionContext;
import fr.example.conditions.context.ConditionEvaluator;
import fr.example.game.country.CountryRuntime;
import fr.example.parties.Party;
import fr.example.parties.PartyRegistry;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class CoalitionService {

    private CoalitionService() {}

    private static final ConditionEvaluator EVALUATOR =
            new ConditionEvaluator();

    private static void ensureLoaded() {
        if (CoalitionRegistry.isEmpty()) {
            CoalitionLoader.loadAll();
        }
    }

    public static List<CoalitionDef> getAvailableCoalitions(CountryRuntime country) {
        ensureLoaded();

        List<CoalitionDef> out = new ArrayList<>();
        if (country == null) return out;

        for (CoalitionDef def : CoalitionRegistry.getAll()) {
            if (def == null) continue;
            if (canFormCoalition(country, def)) {
                out.add(def);
            }
        }

        return out;
    }

    public static boolean canFormCoalition(CountryRuntime country, CoalitionDef def) {
        if (country == null || def == null) return false;

        if (!isCountryAllowed(country, def)) return false;
        if (!conditionsMatch(country, def)) return false;

        List<String> compatible = getCompatibleActiveLegalPartyIds(country, def);

        if (compatible.size() < def.getMinParties()) return false;

        return ideologyRuleMatches(def, compatible);
    }

    public static boolean formCoalition(CountryRuntime country, String coalitionId) {
        if (country == null || coalitionId == null || coalitionId.isBlank()) return false;

        ensureLoaded();

        CoalitionDef def = CoalitionRegistry.get(coalitionId);
        if (def == null) return false;
        if (!canFormCoalition(country, def)) return false;

        List<String> compatible = getCompatibleActiveLegalPartyIds(country, def);

        if (compatible.size() < def.getMinParties()) return false;
        if (!ideologyRuleMatches(def, compatible)) return false;

        country.setActiveCoalitionId(def.getId());
        country.setCoalitionMembers(compatible);

        System.out.println("[COALITION] formed country=" + country.getId()
                + " coalition=" + def.getId()
                + " members=" + compatible);

        return true;
    }

    public static boolean clearCoalition(CountryRuntime country) {
        if (country == null) return false;
        country.clearCoalition();
        System.out.println("[COALITION] cleared country=" + country.getId());
        return true;
    }

    public static boolean inviteParty(CountryRuntime country, String partyId) {
        if (country == null || partyId == null || partyId.isBlank()) return false;

        ensureLoaded();

        String coalitionId = country.getActiveCoalitionId();
        if (coalitionId == null || coalitionId.isBlank()) return false;

        CoalitionDef def = CoalitionRegistry.get(coalitionId);
        if (def == null) return false;

        if (!canPartyJoinCoalition(country, def, partyId)) return false;

        List<String> next = new ArrayList<>(country.getCoalitionMemberPartyIds());
        if (!next.contains(partyId)) next.add(partyId);

        if (!ideologyRuleMatches(def, next)) {
            return false;
        }

        country.addCoalitionMember(partyId);

        System.out.println("[COALITION] invited country=" + country.getId()
                + " coalition=" + coalitionId
                + " party=" + partyId);

        return true;
    }

    public static boolean removeParty(CountryRuntime country, String partyId) {
        if (country == null || partyId == null || partyId.isBlank()) return false;

        String coalitionId = country.getActiveCoalitionId();
        if (coalitionId == null || coalitionId.isBlank()) return false;

        List<String> current = new ArrayList<>(country.getCoalitionMemberPartyIds());
        if (!current.contains(partyId)) return false;

        ensureLoaded();

        CoalitionDef def = CoalitionRegistry.get(coalitionId);
        if (def == null) return false;

        List<String> next = new ArrayList<>(current);
        next.removeIf(id -> partyId.equalsIgnoreCase(id));

        if (next.isEmpty()) {
            country.clearCoalition();
            System.out.println("[COALITION] removed last member => cleared country=" + country.getId()
                    + " coalition=" + coalitionId);
            return true;
        }

        if (next.size() < def.getMinParties()) {
            country.clearCoalition();
            System.out.println("[COALITION] remove would break min_parties => cleared country=" + country.getId()
                    + " coalition=" + coalitionId);
            return true;
        }

        if (!ideologyRuleMatches(def, next)) {
            country.clearCoalition();
            System.out.println("[COALITION] remove would break ideology rule => cleared country=" + country.getId()
                    + " coalition=" + coalitionId);
            return true;
        }

        if (!invokeRemoveCoalitionMember(country, partyId)) {
            return false;
        }

        System.out.println("[COALITION] removed country=" + country.getId()
                + " coalition=" + coalitionId
                + " party=" + partyId);

        return true;
    }

    private static boolean invokeRemoveCoalitionMember(CountryRuntime country, String partyId) {
        try {
            Method m = country.getClass().getMethod("removeCoalitionMember", String.class);
            Object out = m.invoke(country, partyId);
            if (out instanceof Boolean b) return b;
            return true;
        } catch (NoSuchMethodException ignored) {
        } catch (Throwable t) {
            System.err.println("[COALITION] removeCoalitionMember error: " + t);
            return false;
        }

        try {
            List<String> next = new ArrayList<>(country.getCoalitionMemberPartyIds());
            next.removeIf(id -> partyId.equalsIgnoreCase(id));
            country.setCoalitionMembers(next);
            return true;
        } catch (Throwable t) {
            System.err.println("[COALITION] fallback setCoalitionMembers error: " + t);
            return false;
        }
    }

    public static boolean canPartyJoinCoalition(CountryRuntime country, CoalitionDef def, String partyId) {
        if (country == null || def == null || partyId == null || partyId.isBlank()) return false;

        if (!country.getPartyContext().isPartyActive(partyId)) return false;
        if (!country.getPartyContext().isLegal(partyId)) return false;
        if (country.isPartyInCoalition(partyId)) return false;

        Party p = PartyRegistry.get(partyId);
        if (p == null) return false;

        return partyMatchesCoalitionIdeologies(def, p);
    }

    public static List<String> getInvitablePartyIds(CountryRuntime country) {
        List<String> out = new ArrayList<>();
        if (country == null) return out;

        ensureLoaded();

        String coalitionId = country.getActiveCoalitionId();
        if (coalitionId == null || coalitionId.isBlank()) return out;

        CoalitionDef def = CoalitionRegistry.get(coalitionId);
        if (def == null) return out;

        for (String partyId : country.getPartyContext().getPopularitiesRaw().keySet()) {
            if (canPartyJoinCoalition(country, def, partyId)) {
                out.add(partyId);
            }
        }

        out.sort((a, b) -> {
            int pa = PartyRegistry.getPositionSafe(a);
            int pb = PartyRegistry.getPositionSafe(b);
            if (pa != pb) return Integer.compare(pa, pb);
            return a.compareToIgnoreCase(b);
        });

        return out;
    }

    private static boolean isCountryAllowed(CountryRuntime country, CoalitionDef def) {
        if (country == null || def == null) return false;

        if (def.isGeneric()) return true;

        List<String> allowed = def.getAllowed();
        if (allowed.isEmpty()) return false;

        return allowed.contains(country.getId());
    }

    private static boolean conditionsMatch(CountryRuntime country, CoalitionDef def) {
        try {
            ConditionContext ctx = buildConditionContext(country);
            return EVALUATOR.matches(
                    def.getConditions(),
                    ctx,
                    country.getPartyContext()
            );
        } catch (Throwable t) {
            System.err.println("[COALITION] conditionsMatch error coalition=" + def.getId() + " : " + t);
            return false;
        }
    }

    private static ConditionContext buildConditionContext(CountryRuntime country) {
        ConditionContext ctx = new ConditionContext();

        String ideologyId = null;
        try {
            if (country.getIdeology() != null) ideologyId = country.getIdeology().getId();
        } catch (Throwable ignored) {}

        if (ideologyId == null) {
            try {
                Method m = country.getIdeology().getClass().getMethod("getName");
                Object out = m.invoke(country.getIdeology());
                ideologyId = (out == null) ? null : String.valueOf(out);
            } catch (Throwable ignored) {}
        }

        ctx.bindCountry(
                country.getId(),
                ideologyId,
                country.getRulingPartyId(),
                false,
                country.getGovernmentRepresentation(),
                country.getGovernmentExecutive(),
                country.getGovernmentSuffrage(),
                country.getGovernmentPartySystem()
        );

        for (var e : country.getPartyContext().getPopularitiesRaw().entrySet()) {
            ctx.parties().setPartyPopularity(e.getKey(), e.getValue());
            ctx.parties().setLegal(e.getKey(), country.getPartyContext().isLegal(e.getKey()));
        }

        return ctx;
    }

    private static List<String> getCompatibleActiveLegalPartyIds(CountryRuntime country, CoalitionDef def) {
        List<String> out = new ArrayList<>();
        if (country == null || def == null) return out;

        for (String partyId : country.getPartyContext().getPopularitiesRaw().keySet()) {

            if (!country.getPartyContext().isPartyActive(partyId)) continue;
            if (!country.getPartyContext().isLegal(partyId)) continue;

            Party p = PartyRegistry.get(partyId);
            if (p == null) continue;

            if (partyMatchesCoalitionIdeologies(def, p)) {
                out.add(partyId);
            }
        }

        out.sort((a, b) -> {
            int pa = PartyRegistry.getPositionSafe(a);
            int pb = PartyRegistry.getPositionSafe(b);
            if (pa != pb) return Integer.compare(pa, pb);
            return a.compareToIgnoreCase(b);
        });

        return out;
    }

    private static boolean partyMatchesCoalitionIdeologies(CoalitionDef def, Party party) {
        if (def == null || party == null) return false;

        List<String> coalitionIdeologies = def.getIdeologies();
        if (coalitionIdeologies.isEmpty()) return true;

        for (String ideology : coalitionIdeologies) {
            if (party.hasIdeology(ideology)) {
                return true;
            }
        }
        return false;
    }

    private static boolean ideologyRuleMatches(CoalitionDef def, List<String> partyIds) {
        if (def == null) return false;
        if (partyIds == null || partyIds.size() < def.getMinParties()) return false;

        List<String> coalitionIdeologies = def.getIdeologies();
        if (coalitionIdeologies.isEmpty()) return true;

        Set<String> represented = new HashSet<>();

        for (String partyId : partyIds) {
            Party p = PartyRegistry.get(partyId);
            if (p == null) continue;

            for (String ideology : coalitionIdeologies) {
                if (p.hasIdeology(ideology)) {
                    represented.add(ideology);
                }
            }
        }

        String mode = def.getIdeologyMode();

        switch (mode) {
            case "and":
                return represented.containsAll(coalitionIdeologies);

            case "at_least":
                return represented.size() >= def.getIdeologyAtLeast();

            case "or":
            default:
                return !represented.isEmpty();
        }
    }
}