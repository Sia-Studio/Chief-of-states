// file: src/main/java/fr/example/title/TitleService.java
package fr.example.title;

import fr.example.conditions.ConditionContext;
import fr.example.game.country.CountryRuntime;
import fr.example.government.GovernmentModel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class TitleService {

    private TitleService() {}

    private static final class Candidate {
        private final TitleDef def;
        private final boolean explicitRuntime;
        private final int addOrderIndex;

        private Candidate(TitleDef def, boolean explicitRuntime, int addOrderIndex) {
            this.def = def;
            this.explicitRuntime = explicitRuntime;
            this.addOrderIndex = addOrderIndex;
        }
    }

    public static ResolvedTitleSet resolveTitles(CountryRuntime country) {
        if (country == null) {
            return new ResolvedTitleSet(null, null, null);
        }

        GovernmentModel gov;
        try {
            gov = new GovernmentModel(
                    country.getGovernmentRepresentation(),
                    country.getGovernmentExecutive(),
                    country.getGovernmentSuffrage(),
                    country.getGovernmentPartySystem()
            );
        } catch (Throwable t) {
            return new ResolvedTitleSet(null, null, null);
        }

        return resolveTitles(country, gov);
    }

    public static ResolvedTitleSet resolveTitles(CountryRuntime country, GovernmentModel gov) {
        if (country == null || gov == null) {
            return new ResolvedTitleSet(null, null, null);
        }

        ConditionContext ctx = new ConditionContext();
        ctx.bindCountry(country);

        List<Candidate> candidates = collectCandidates(country, gov, ctx);
        if (candidates.isEmpty()) {
            return new ResolvedTitleSet(null, null, null);
        }

        candidates.sort(candidateComparator());

        String governmentLocKey = resolveBestGovernmentLocKey(candidates);
        String representationTitleLocKey = resolveBestRepresentationTitleLocKey(candidates);
        String executiveTitleLocKey = resolveBestExecutiveTitleLocKey(candidates);

        return new ResolvedTitleSet(
                emptyToNull(governmentLocKey),
                emptyToNull(representationTitleLocKey),
                emptyToNull(executiveTitleLocKey)
        );
    }

    public static List<TitleDef> resolveAllMatchingTitles(CountryRuntime country, GovernmentModel gov, ConditionContext ctx) {
        List<Candidate> candidates = collectCandidates(country, gov, ctx);
        candidates.sort(candidateComparator());

        List<TitleDef> out = new ArrayList<>();
        for (Candidate c : candidates) {
            out.add(c.def);
        }
        return out;
    }

    private static String resolveBestGovernmentLocKey(List<Candidate> candidates) {
        for (Candidate c : candidates) {
            if (c.def != null && c.def.hasGovernmentLocKey()) {
                return c.def.getGovernmentLocKey();
            }
        }
        return null;
    }

    private static String resolveBestRepresentationTitleLocKey(List<Candidate> candidates) {
        for (Candidate c : candidates) {
            if (c.def != null && c.def.hasRepresentationTitleLocKey()) {
                return c.def.getRepresentationTitleLocKey();
            }
        }
        return null;
    }

    private static String resolveBestExecutiveTitleLocKey(List<Candidate> candidates) {
        for (Candidate c : candidates) {
            if (c.def != null && c.def.hasExecutiveTitleLocKey()) {
                return c.def.getExecutiveTitleLocKey();
            }
        }
        return null;
    }

    private static List<Candidate> collectCandidates(CountryRuntime country, GovernmentModel gov, ConditionContext ctx) {
        List<Candidate> out = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();

        List<String> explicitIds = country.getActiveTitleIdsInAddOrder();
        for (int i = 0; i < explicitIds.size(); i++) {
            String id = explicitIds.get(i);
            if (id == null || id.isBlank()) continue;

            TitleDef def = TitleRegistry.getById(id.trim());
            if (def == null) continue;
            if (!def.matches(country, gov, ctx)) continue;

            String normId = def.getId().trim().toLowerCase();
            if (seen.add(normId)) {
                out.add(new Candidate(def, true, i));
            }
        }

        List<TitleDef> autos = TitleRegistry.findAutoApplyMatches(country, gov, ctx);
        for (TitleDef def : autos) {
            if (def == null) continue;

            String normId = def.getId().trim().toLowerCase();
            if (seen.add(normId)) {
                out.add(new Candidate(def, false, -1));
            }
        }

        return out;
    }

    private static Comparator<Candidate> candidateComparator() {
        return (a, b) -> {
            int byPriority = Integer.compare(b.def.getPriority(), a.def.getPriority());
            if (byPriority != 0) return byPriority;

            int byExplicit = Boolean.compare(b.explicitRuntime, a.explicitRuntime);
            if (byExplicit != 0) return byExplicit;

            int byRecency = Integer.compare(b.addOrderIndex, a.addOrderIndex);
            if (byRecency != 0) return byRecency;

            return a.def.getId().compareToIgnoreCase(b.def.getId());
        };
    }

    public static String resolveGovernmentLocKey(CountryRuntime country, GovernmentModel gov) {
        ResolvedTitleSet set = resolveTitles(country, gov);
        return emptyToNull(set.getGovernmentLocKey());
    }

    public static String resolveRepresentationTitleLocKey(CountryRuntime country, GovernmentModel gov) {
        ResolvedTitleSet set = resolveTitles(country, gov);
        return emptyToNull(set.getRepresentationTitleLocKey());
    }

    public static String resolveExecutiveTitleLocKey(CountryRuntime country, GovernmentModel gov) {
        ResolvedTitleSet set = resolveTitles(country, gov);
        return emptyToNull(set.getExecutiveTitleLocKey());
    }

    private static String emptyToNull(String s) {
        return (s == null || s.trim().isEmpty()) ? null : s.trim();
    }
}