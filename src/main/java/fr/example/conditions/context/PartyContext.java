// file: src/main/java/fr/example/conditions/context/PartyContext.java
package fr.example.conditions.context;

import fr.example.parties.Party;
import fr.example.parties.PartyRegistry;

import java.util.*;

/**
 * Contexte politique HOI4-style (PAR PAYS).
 *
 * SOURCE UNIQUE :
 * - popularité brute des partis
 *
 * DÉRIVÉS :
 * - support public = TOUS les partis
 * - force politique = partis LÉGAUX uniquement
 * - force politique affichée = TOP 2 partis (LOPIKAK)
 * - support idéologique (calculé dynamiquement)
 */
public final class PartyContext {

    // =================================================
    // SOURCE UNIQUE (BRUT)
    // =================================================
    private final Map<String, Integer> partyPopularities =
            new LinkedHashMap<>();

    // =================================================
    // LÉGALITÉ (PAR PAYS)
    // =================================================
    private final Set<String> legalParties =
            new HashSet<>();

    private final Set<String> illegalParties =
            new HashSet<>();

    // =================================================
    // INJECTION BRUTE
    // =================================================
    public void setPartyPopularity(String partyId, int value) {

        if (partyId == null) return;

        partyPopularities.put(
                partyId,
                Math.max(0, value)
        );
    }

    // =================================================
    // ÉTAT
    // =================================================
    public boolean isPartyActive(String partyId) {

        return partyId != null
                && partyPopularities.containsKey(partyId);
    }

    // =================================================
    // LÉGALITÉ
    // =================================================
    public void setLegal(String partyId, boolean legal) {

        if (partyId == null) return;

        if (legal) {
            illegalParties.remove(partyId);
            legalParties.add(partyId);
        } else {
            legalParties.remove(partyId);
            illegalParties.add(partyId);
        }
    }

    /**
     * Par défaut : légal si non explicitement interdit.
     */
    public boolean isLegal(String partyId) {

        if (partyId == null) return false;

        if (illegalParties.contains(partyId)) {
            return false;
        }

        return true;
    }

    public Set<String> getLegalParties() {
        return Collections.unmodifiableSet(legalParties);
    }

    public Set<String> getIllegalParties() {
        return Collections.unmodifiableSet(illegalParties);
    }

    // =================================================
    // SUPPORT PUBLIC (TOUS)
    // =================================================
    public int getPublicSupport(String partyId) {

        return getNormalized(
                getPublicSupportRaw(),
                partyId
        );
    }

    public Map<String, Integer> getPublicSupportRaw() {

        return normalize(partyPopularities);
    }

    // =================================================
    // FORCE POLITIQUE (LÉGAUX UNIQUEMENT)
    // =================================================
    public int getPoliticalForce(String partyId) {

        return getNormalized(
                getPoliticalForceRaw(),
                partyId
        );
    }

    public Map<String, Integer> getPoliticalForceRaw() {

        Map<String, Integer> legalOnly =
                new LinkedHashMap<>();

        for (var e : partyPopularities.entrySet()) {

            if (isLegal(e.getKey())) {
                legalOnly.put(
                        e.getKey(),
                        e.getValue()
                );
            }
        }

        return normalize(legalOnly);
    }

    // =================================================
    // FORCE POLITIQUE AFFICHÉE (LOPIKAK)
    // =================================================
    public Map<String, Integer> getDisplayedPoliticalForceRaw() {

        Map<String, Integer> raw = getPoliticalForceRaw();

        if (raw.isEmpty()) return raw;

        // Trier DESC
        List<Map.Entry<String, Integer>> sorted =
                new ArrayList<>(raw.entrySet());

        sorted.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));

        // Limite : 2 partis max
        int limit = sorted.size() >= 2 ? 2 : 1;

        List<Map.Entry<String, Integer>> top =
                sorted.subList(0, limit);

        // Recalcul total
        int total = top.stream()
                .mapToInt(Map.Entry::getValue)
                .sum();

        Map<String, Integer> out =
                new LinkedHashMap<>();

        if (total <= 0) return out;

        // Renormalisation à 100%
        for (var e : top) {

            int pct = (int) Math.round(
                    (e.getValue() * 100.0) / total
            );

            out.put(e.getKey(), pct);
        }

        return out;
    }

    public int getDisplayedPoliticalForce(String partyId) {

        return getNormalized(
                getDisplayedPoliticalForceRaw(),
                partyId
        );
    }

    // =================================================
    // SUPPORT PAR IDEOLOGIE
    // =================================================
    public int getPublicSupportForIdeology(String ideologyId) {

        if (ideologyId == null || ideologyId.isBlank()) {
            return 0;
        }

        int total = 0;

        Map<String, Integer> publicSupport =
                getPublicSupportRaw();

        for (var e : publicSupport.entrySet()) {

            Party p = PartyRegistry.get(e.getKey());

            if (p != null && p.hasIdeology(ideologyId)) {
                total += e.getValue();
            }
        }

        return total;
    }

    public int getPoliticalForceForIdeology(String ideologyId) {

        if (ideologyId == null || ideologyId.isBlank()) {
            return 0;
        }

        int total = 0;

        Map<String, Integer> force =
                getPoliticalForceRaw();

        for (var e : force.entrySet()) {

            Party p = PartyRegistry.get(e.getKey());

            if (p != null && p.hasIdeology(ideologyId)) {
                total += e.getValue();
            }
        }

        return total;
    }

    // =================================================
    // NORMALISATION
    // =================================================
    private Map<String, Integer> normalize(
            Map<String, Integer> source
    ) {

        int total = source.values()
                .stream()
                .mapToInt(Integer::intValue)
                .sum();

        Map<String, Integer> out =
                new LinkedHashMap<>();

        if (total <= 0) return out;

        for (var e : source.entrySet()) {

            int pct = (int) Math.round(
                    (e.getValue() * 100.0) / total
            );

            out.put(e.getKey(), pct);
        }

        return out;
    }

    private int getNormalized(
            Map<String, Integer> map,
            String key
    ) {

        if (key == null) return 0;

        return map.getOrDefault(key, 0);
    }

    // =================================================
    // RESET
    // =================================================
    public void reset() {

        partyPopularities.clear();
        legalParties.clear();
        illegalParties.clear();
    }

    // =================================================
    // POPULARITÉS BRUTES (SOURCE UNIQUE)
    // =================================================
    public Map<String, Integer> getPopularitiesRaw() {

        return Collections.unmodifiableMap(
                partyPopularities
        );
    }

    // =================================================
    // DEBUG
    // =================================================
    @Override
    public String toString() {

        return "PartyContext{" +
                "popularities=" + partyPopularities +
                ", legal=" + legalParties +
                ", illegal=" + illegalParties +
                '}';
    }
}