// file: src/main/java/fr/example/map/MapRenderSettings.java
package fr.example.map;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Settings runtime centralisés pour le rendu carte.
 *
 * Feature actuelle :
 * - activation / désactivation du filtre couleur politique des pays
 *
 * Règle :
 * - l'état est lu par le pipeline de rendu
 * - l'état est piloté par des actions GUI propres
 */
public final class MapRenderSettings {

    private static final AtomicBoolean POLITICAL_OVERLAY_ENABLED = new AtomicBoolean(true);

    private MapRenderSettings() {}

    public static boolean isPoliticalOverlayEnabled() {
        return POLITICAL_OVERLAY_ENABLED.get();
    }

    public static void setPoliticalOverlayEnabled(boolean enabled) {
        POLITICAL_OVERLAY_ENABLED.set(enabled);
    }

    public static void enablePoliticalOverlay() {
        POLITICAL_OVERLAY_ENABLED.set(true);
    }

    public static void disablePoliticalOverlay() {
        POLITICAL_OVERLAY_ENABLED.set(false);
    }

    public static void togglePoliticalOverlay() {
        POLITICAL_OVERLAY_ENABLED.set(!POLITICAL_OVERLAY_ENABLED.get());
    }
}