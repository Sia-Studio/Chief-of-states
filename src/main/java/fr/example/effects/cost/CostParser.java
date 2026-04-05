// file: src/main/java/fr/example/effects/cost/CostParser.java
package fr.example.effects.cost;

/**
 * Parser des coûts Dedda.
 * Relié aux vraies classes de coût existantes.
 */
public final class CostParser {

    private CostParser() {}

    public static Cost parse(String key, String value) {

        key = key.toLowerCase();

        switch (key) {

            // =========================
            // INFLUENCE POLITIQUE
            // =========================
            case "political_influence":
            case "influence": {
                long amount = Long.parseLong(value);
                return new PoliticalInfluenceCost(amount);
            }

            // =========================
            // POLITICAL POWER (TEMP)
            // =========================
            case "political_power": {
                int amount = Integer.parseInt(value);
                return new PoliticalPowerCost(amount);
            }

            // =========================
            // ✅ ADMIN POINTS
            // =========================
            case "ap":
            case "admin_points": {
                long amount = Long.parseLong(value);
                return new AdminPointsCost(amount);
            }

            // =========================
            // UNKNOWN
            // =========================
            default:
                throw new IllegalArgumentException(
                        "Unknown cost key: " + key
                );
        }
    }
}