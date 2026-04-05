// file: src/main/java/fr/example/culture/CultureData.java
package fr.example.culture;

/**
 * Donnée culture humaine (data-driven).
 * ✅ Ajout des cultures graphiques (civil/military)
 */
public final class CultureData {

    private final String id;
    private final String name;
    private final String continentCulture;
    private final String heritage;
    private final String protoCulture;
    private final String descriptionKey;

    // ✅ NEW
    private final String graphicalCivilianCulture;
    private final String graphicalMilitaryCulture;

    /**
     * ✅ Backward-compatible ctor (ancien format)
     * -> les cultures graphiques retombent sur l'id.
     */
    public CultureData(
            String id,
            String name,
            String continentCulture,
            String heritage,
            String protoCulture,
            String descriptionKey
    ) {
        this(
                id,
                name,
                continentCulture,
                heritage,
                protoCulture,
                descriptionKey,
                /*gfx civ*/ id,
                /*gfx mil*/ id
        );
    }

    /**
     * ✅ Nouveau ctor complet
     */
    public CultureData(
            String id,
            String name,
            String continentCulture,
            String heritage,
            String protoCulture,
            String descriptionKey,
            String graphicalCivilianCulture,
            String graphicalMilitaryCulture
    ) {
        this.id = id;
        this.name = name;
        this.continentCulture = continentCulture;
        this.heritage = heritage;
        this.protoCulture = protoCulture;
        this.descriptionKey = descriptionKey;

        this.graphicalCivilianCulture = graphicalCivilianCulture;
        this.graphicalMilitaryCulture = graphicalMilitaryCulture;
    }

    public String getId() { return id; }
    public String getName() { return name; }

    /** Groupe culturel large (ex: Yamanian) */
    public String getContinentCulture() { return continentCulture; }

    /** Culture parente directe */
    public String getHeritage() { return heritage; }

    /** Racine historique */
    public String getProtoCulture() { return protoCulture; }

    /** Clé de localisation */
    public String getDescriptionKey() { return descriptionKey; }

    // =================================================
    // ✅ GRAPHICAL CULTURES
    // =================================================
    public String getGraphicalCivilianCulture() {
        if (graphicalCivilianCulture == null || graphicalCivilianCulture.isBlank()) return id;
        return graphicalCivilianCulture;
    }

    public String getGraphicalMilitaryCulture() {
        if (graphicalMilitaryCulture == null || graphicalMilitaryCulture.isBlank()) return id;
        return graphicalMilitaryCulture;
    }
}