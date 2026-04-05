// file: src/main/java/fr/example/laws/LawCost.java
package fr.example.laws;

/**
 * LawCost — coût d'une loi sous forme de 2 ressources :
 * - influence_cost (Political Influence)
 * - ap_cost (Admin Points)
 *
 * Utilisé pour :
 * - on_click_cost (au clic "voter")
 * - on_enact_cost (au démarrage promulgation)
 */
public final class LawCost {

    private final long influenceCost;
    private final long apCost;

    public LawCost(long influenceCost, long apCost) {
        this.influenceCost = Math.max(0L, influenceCost);
        this.apCost = Math.max(0L, apCost);
    }

    public long getInfluenceCost() {
        return influenceCost;
    }

    public long getApCost() {
        return apCost;
    }

    public boolean isEmpty() {
        return influenceCost <= 0 && apCost <= 0;
    }

    public static LawCost empty() {
        return new LawCost(0L, 0L);
    }

    @Override
    public String toString() {
        return "LawCost{influence=" + influenceCost + ", ap=" + apCost + "}";
    }
}