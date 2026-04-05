// file: src/main/java/fr/example/laws/LawCostUtils.java
package fr.example.laws;

import fr.example.effects.cost.AdminPointsCost;
import fr.example.effects.cost.CompositeCost;
import fr.example.effects.cost.PoliticalInfluenceCost;

/**
 * LawCostUtils — helpers
 */
public final class LawCostUtils {

    private LawCostUtils() {}

    public static CompositeCost toCompositeCost(LawCost c) {
        CompositeCost out = new CompositeCost();
        if (c == null) return out;

        if (c.getInfluenceCost() > 0) {
            out.add(new PoliticalInfluenceCost(c.getInfluenceCost()));
        }
        if (c.getApCost() > 0) {
            out.add(new AdminPointsCost(c.getApCost()));
        }

        return out;
    }
}