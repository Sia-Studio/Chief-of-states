// file: src/main/java/fr/example/map/mappanelgroup/MapVisualTilt.java
package fr.example.map.mappanelgroup;

/**
 * Helper conservé pour compatibilité d'architecture.
 *
 * IMPORTANT :
 * Le tilt géométrique réel a été désactivé car il casse
 * l'alignement entre rendu et picking raster.
 *
 * La sensation de relief doit être obtenue via :
 * - HeightmapOverlayRenderer
 * - ombres / highlights / contraste
 *
 * et non via une rotation géométrique de la carte.
 */
public final class MapVisualTilt {

    private MapVisualTilt() {}

    public static void apply() {
        // no-op volontaire
    }
}