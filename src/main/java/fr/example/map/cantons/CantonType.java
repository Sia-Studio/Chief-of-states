// file: src/main/java/fr/example/map/cantons/CantonType.java
package fr.example.map.cantons;

public enum CantonType {
    LAND(false),
    OCEAN(true),
    LAKE(true); // ✅ nouveau : se comporte comme OCEAN pour l’instant

    private final boolean oceanLike;

    CantonType(boolean oceanLike) {
        this.oceanLike = oceanLike;
    }

    /**
     * Parsing tolérant pour tes fichiers (csv/json/gui/etc.)
     * - "ocean" -> OCEAN
     * - "lake"  -> LAKE
     * - défaut  -> LAND
     */
    public static CantonType fromString(String s) {
        if (s == null) return LAND;
        String t = s.trim();
        if (t.isEmpty()) return LAND;

        if ("ocean".equalsIgnoreCase(t)) return OCEAN;
        if ("lake".equalsIgnoreCase(t)) return LAKE;

        // optionnel: tolérer des variantes
        if ("water".equalsIgnoreCase(t)) return OCEAN;
        if ("lac".equalsIgnoreCase(t)) return LAKE;

        return LAND;
    }

    /**
     * ✅ API stable : "ocean-like" = OCEAN + LAKE
     * (on garde le nom isOcean() pour compat)
     */
    public boolean isOcean() {
        return oceanLike;
    }

    /** Optionnel (lisibilité) */
    public boolean isLand() {
        return !oceanLike;
    }
}