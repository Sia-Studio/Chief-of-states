package fr.example.laws;

import fr.example.conditions.ConditionContext;
import fr.example.conditions.context.ConditionEvaluator;
import fr.example.conditions.context.PartyContext;
import fr.example.game.country.CountryRuntime;
import fr.example.ideology.Ideology;
import fr.example.ideology.IdeologyService;
import fr.example.parties.Party;
import fr.example.parties.PartyRegistry;

import java.util.*;

/**
 * LawPreferenceService
 *
 * RÈGLE COS WM :
 * Si une loi active est autant ou plus populaire qu'une loi inactive du même slot
 * ET que cette loi inactive est soutenue par le bloc politique majoritaire,
 * alors la loi active reçoit 0% de support.
 *
 * Définitions :
 * - "populaire" = score politique agrégé (computeCountryLawScore)
 * - "bloc majoritaire" = plus petit ensemble de partis triés par poids décroissant
 *   dont le cumul atteint au moins 50%
 * - "soutenue par le bloc majoritaire" = au moins un parti du bloc lui donne points > 0
 */
public final class LawPreferenceService {

    private static final IdeologyService IDEOLOGIES = new IdeologyService();

    public static final int DEFAULT_ENACT_SUPPORT_REQUIRED = 50;

    private LawPreferenceService() {}

    public enum WeightMode {
        PUBLIC_SUPPORT,
        POLITICAL_FORCE
    }

    // =================================================
    // POINTS (IDEO -> SLOT -> LAW)
    // =================================================

    public static int getPointsForIdeology(String ideologyId, String slotId, String lawId) {
        if (ideologyId == null || slotId == null || lawId == null) return 0;

        Ideology ideo = IDEOLOGIES.findById(ideologyId);
        if (ideo == null) return 0;

        Map<String, Map<String, Integer>> laws = ideo.getLaws();
        if (laws == null || laws.isEmpty()) return 0;

        Map<String, Integer> slot = laws.get(slotId);
        if (slot == null || slot.isEmpty()) return 0;

        Integer pts = slot.get(lawId);
        return (pts == null) ? 0 : pts;
    }

    public static int getPointsForParty(String partyId, String slotId, String lawId) {
        if (partyId == null) return 0;
        Party p = PartyRegistry.get(partyId);
        if (p == null) return 0;
        return getPointsForParty(p, slotId, lawId);
    }

    /**
     * Multi-idéologies :
     * on garde le meilleur score positif.
     */
    private static int getPointsForParty(Party party, String slotId, String lawId) {
        if (party == null || slotId == null || lawId == null) return 0;

        int best = 0;

        List<String> ideologies = party.getIdeologies();
        if (ideologies != null && !ideologies.isEmpty()) {
            for (String ideologyId : ideologies) {
                int pts = getPointsForIdeology(ideologyId, slotId, lawId);
                if (pts > best) best = pts;
            }
            return best;
        }

        String legacy = party.getIdeology();
        return getPointsForIdeology(legacy, slotId, lawId);
    }

    // =================================================
    // SCORE AGRÉGÉ PAYS
    // =================================================

    public static int computeCountryLawScore(
            PartyContext partyCtx,
            String slotId,
            String lawId,
            WeightMode mode
    ) {
        if (partyCtx == null || slotId == null || lawId == null) return 0;
        if (mode == null) mode = WeightMode.POLITICAL_FORCE;

        Map<String, Integer> weights = getWeights(partyCtx, mode);
        if (weights.isEmpty()) return 0;

        long total = 0L;

        for (Map.Entry<String, Integer> e : weights.entrySet()) {
            String partyId = e.getKey();
            int pct = (e.getValue() == null) ? 0 : e.getValue();
            if (pct <= 0) continue;

            Party p = PartyRegistry.get(partyId);
            if (p == null) continue;

            int points = getPointsForParty(p, slotId, lawId);
            if (points == 0) continue;

            total += (long) pct * (long) points;
        }

        if (total > Integer.MAX_VALUE) return Integer.MAX_VALUE;
        if (total < Integer.MIN_VALUE) return Integer.MIN_VALUE;
        return (int) total;
    }

    // =================================================
    // SUPPORT BRUT (0..100)
    // =================================================

    private static int computeLawSupportPercentRaw(
            PartyContext partyCtx,
            String slotId,
            String lawId,
            WeightMode mode
    ) {
        if (partyCtx == null || slotId == null || lawId == null) return 0;
        if (mode == null) mode = WeightMode.POLITICAL_FORCE;

        Map<String, Integer> weights = getWeights(partyCtx, mode);
        if (weights.isEmpty()) return 0;

        int totalSupport = 0;

        for (Map.Entry<String, Integer> e : weights.entrySet()) {
            String partyId = e.getKey();
            int pct = (e.getValue() == null) ? 0 : e.getValue();
            if (pct <= 0) continue;

            Party p = PartyRegistry.get(partyId);
            if (p == null) continue;

            int points = getPointsForParty(p, slotId, lawId);
            if (points > 0) {
                totalSupport += pct;
            }
        }

        return clampPercent(totalSupport);
    }

    // =================================================
    // SUPPORT FINAL (legacy)
    // =================================================

    public static int computeLawSupportPercent(
            PartyContext partyCtx,
            String slotId,
            String lawId,
            WeightMode mode
    ) {
        System.out.println("[LAW SUPPORT][LEGACY OVERLOAD CALLED] slot=" + slotId + " law=" + lawId);
        return computeLawSupportPercentRaw(partyCtx, slotId, lawId, mode);
    }

    // =================================================
    // SUPPORT FINAL (avec pays)
    // =================================================

    public static int computeLawSupportPercent(
            CountryRuntime country,
            PartyContext partyCtx,
            String slotId,
            String lawId,
            WeightMode mode
    ) {
        System.out.println("[LAW SUPPORT][COUNTRY OVERLOAD CALLED] country="
                + (country == null ? "null" : country.getId())
                + " slot=" + slotId
                + " law=" + lawId
                + " mode=" + mode);

        int rawSupport = computeLawSupportPercentRaw(
                partyCtx,
                slotId,
                lawId,
                mode
        );

        if (country == null || partyCtx == null || slotId == null || slotId.isBlank() || lawId == null || lawId.isBlank()) {
            System.out.println("[LAW SUPPORT][COUNTRY OVERLOAD EARLY RETURN] rawSupport=" + rawSupport);
            return rawSupport;
        }

        String activeLawId = country.getActiveLawId(slotId);
        if (activeLawId == null || activeLawId.isBlank()) {
            System.out.println("[LAW SUPPORT][NO ACTIVE LAW] country=" + country.getId() + " slot=" + slotId);
            return rawSupport;
        }

        // règle spéciale uniquement pour la loi active
        if (!activeLawId.equalsIgnoreCase(lawId)) {
            System.out.println("[LAW SUPPORT][NOT ACTIVE LAW] slot=" + slotId
                    + " activeLaw=" + activeLawId
                    + " testedLaw=" + lawId
                    + " rawSupport=" + rawSupport);
            return rawSupport;
        }

        LawSlot slot = LawDatabase.getSlot(slotId);
        if (slot == null) {
            System.out.println("[LAW SUPPORT][SLOT NULL] slot=" + slotId + " rawSupport=" + rawSupport);
            return rawSupport;
        }

        int activeScore = computeCountryLawScore(
                partyCtx,
                slotId,
                lawId,
                mode
        );

        List<String> majorityBloc = getMajorityBlocPartyIds(partyCtx, mode);

        System.out.println("[LAW SUPPORT][CHECK] country=" + country.getId()
                + " slot=" + slotId
                + " activeLaw=" + lawId
                + " activeScore=" + activeScore
                + " activeSupport=" + rawSupport
                + " majorityBloc=" + majorityBloc);

        if (majorityBloc.isEmpty()) {
            System.out.println("[LAW SUPPORT][MAJORITY BLOC EMPTY] slot=" + slotId);
            return rawSupport;
        }

        for (Law other : slot.getLaws()) {
            if (other == null || other.getId() == null || other.getId().isBlank()) {
                continue;
            }

            String otherLawId = other.getId();

            if (otherLawId.equalsIgnoreCase(lawId)) {
                continue;
            }

            if (!isLawSupportedByMajorityBloc(majorityBloc, slotId, otherLawId)) {
                System.out.println("[LAW SUPPORT][SKIP] otherLaw=" + otherLawId + " not supported by majority bloc");
                continue;
            }

            int otherScore = computeCountryLawScore(
                    partyCtx,
                    slotId,
                    otherLawId,
                    mode
            );

            int otherSupport = computeLawSupportPercentRaw(
                    partyCtx,
                    slotId,
                    otherLawId,
                    mode
            );

            System.out.println("[LAW SUPPORT][COMPARE] activeLaw=" + lawId
                    + " activeScore=" + activeScore
                    + " otherLaw=" + otherLawId
                    + " otherScore=" + otherScore
                    + " otherSupport=" + otherSupport);

            if (activeScore >= otherScore) {
                System.out.println("[LAW SUPPORT][ACTIVE->0] country=" + country.getId()
                        + " slot=" + slotId
                        + " activeLaw=" + lawId
                        + " activeScore=" + activeScore
                        + " activeSupport=" + rawSupport
                        + " otherLaw=" + otherLawId
                        + " otherScore=" + otherScore
                        + " otherSupport=" + otherSupport
                        + " majorityBloc=" + majorityBloc);
                return 0;
            }
        }

        System.out.println("[LAW SUPPORT][RETURN RAW] slot=" + slotId
                + " law=" + lawId
                + " rawSupport=" + rawSupport);
        return rawSupport;
    }

    public static boolean hasEnoughSupportForEnactment(
            PartyContext partyCtx,
            String slotId,
            String lawId,
            WeightMode mode,
            int requiredPercent
    ) {
        int support = computeLawSupportPercent(partyCtx, slotId, lawId, mode);
        return support >= Math.max(0, requiredPercent);
    }

    public static boolean hasEnoughPoliticalSupport(
            PartyContext partyCtx,
            String slotId,
            String lawId
    ) {
        return hasEnoughSupportForEnactment(
                partyCtx,
                slotId,
                lawId,
                WeightMode.POLITICAL_FORCE,
                DEFAULT_ENACT_SUPPORT_REQUIRED
        );
    }

    // =================================================
    // RANKING DES LOIS D'UN SLOT
    // =================================================

    public static List<String> sortLawIdsForCountry(
            PartyContext partyCtx,
            String slotId,
            WeightMode mode
    ) {
        LawSlot slot = LawDatabase.getSlot(slotId);
        if (slot == null) return List.of();

        List<String> ids = new ArrayList<>();
        for (Law l : slot.getLaws()) {
            if (l != null && l.getId() != null && !l.getId().isBlank()) {
                ids.add(l.getId());
            }
        }

        ids.sort((a, b) -> {
            int sa = computeCountryLawScore(partyCtx, slotId, a, mode);
            int sb = computeCountryLawScore(partyCtx, slotId, b, mode);
            if (sa != sb) return Integer.compare(sb, sa);
            return a.compareToIgnoreCase(b);
        });

        return ids;
    }

    public static Map<String, Integer> getLawScoresForCountry(
            PartyContext partyCtx,
            String slotId,
            WeightMode mode
    ) {
        LawSlot slot = LawDatabase.getSlot(slotId);
        if (slot == null) return Map.of();

        Map<String, Integer> out = new LinkedHashMap<>();

        for (Law l : slot.getLaws()) {
            if (l == null || l.getId() == null || l.getId().isBlank()) continue;
            int score = computeCountryLawScore(partyCtx, slotId, l.getId(), mode);
            out.put(l.getId(), score);
        }

        return out;
    }

    // =================================================
    // MEILLEURE LOI APPLICABLE
    // =================================================

    public static Law findBestLawForCountry(
            PartyContext partyCtx,
            String slotId,
            WeightMode mode,
            ConditionContext ctx,
            PartyContext partiesForConditions,
            ConditionEvaluator evaluator
    ) {
        LawSlot slot = LawDatabase.getSlot(slotId);
        if (slot == null) return null;

        Law best = null;
        int bestScore = Integer.MIN_VALUE;

        for (Law law : slot.getLaws()) {
            if (law == null) continue;

            if (ctx != null && partiesForConditions != null && evaluator != null) {
                if (!law.conditionsMatch(ctx, partiesForConditions, evaluator)) {
                    continue;
                }
            }

            int score = computeCountryLawScore(partyCtx, slotId, law.getId(), mode);

            if (score > bestScore) {
                bestScore = score;
                best = law;
            } else if (score == bestScore && best != null) {
                String a = (law.getId() == null) ? "" : law.getId();
                String b = (best.getId() == null) ? "" : best.getId();
                if (a.compareToIgnoreCase(b) < 0) best = law;
            }
        }

        return best;
    }

    // =================================================
    // INTERNAL
    // =================================================

    private static Map<String, Integer> getWeights(PartyContext partyCtx, WeightMode mode) {
        if (partyCtx == null) return Map.of();

        if (mode == WeightMode.PUBLIC_SUPPORT) {
            return partyCtx.getPublicSupportRaw();
        }
        return partyCtx.getPoliticalForceRaw();
    }

    /**
     * Bloc majoritaire :
     * partis triés du plus fort au plus faible, jusqu'à cumul >= 50.
     */
    private static List<String> getMajorityBlocPartyIds(PartyContext partyCtx, WeightMode mode) {
        Map<String, Integer> weights = getWeights(partyCtx, mode);
        if (weights.isEmpty()) return List.of();

        List<Map.Entry<String, Integer>> entries = new ArrayList<>();
        for (Map.Entry<String, Integer> e : weights.entrySet()) {
            int pct = (e.getValue() == null) ? 0 : e.getValue();
            if (pct > 0) {
                entries.add(Map.entry(e.getKey(), pct));
            }
        }

        entries.sort((a, b) -> {
            int cmp = Integer.compare(b.getValue(), a.getValue());
            if (cmp != 0) return cmp;
            String sa = a.getKey() == null ? "" : a.getKey();
            String sb = b.getKey() == null ? "" : b.getKey();
            return sa.compareToIgnoreCase(sb);
        });

        List<String> out = new ArrayList<>();
        int cumulative = 0;

        for (Map.Entry<String, Integer> e : entries) {
            out.add(e.getKey());
            cumulative += e.getValue();
            if (cumulative >= DEFAULT_ENACT_SUPPORT_REQUIRED) {
                break;
            }
        }

        return out;
    }

    /**
     * Une loi est soutenue par le bloc majoritaire si au moins
     * un parti du bloc lui donne des points > 0.
     */
    private static boolean isLawSupportedByMajorityBloc(
            List<String> majorityBloc,
            String slotId,
            String lawId
    ) {
        if (majorityBloc == null || majorityBloc.isEmpty()) return false;
        if (slotId == null || lawId == null) return false;

        for (String partyId : majorityBloc) {
            if (getPointsForParty(partyId, slotId, lawId) > 0) {
                return true;
            }
        }
        return false;
    }

    private static int clampPercent(int v) {
        if (v < 0) return 0;
        return Math.min(v, 100);
    }
}