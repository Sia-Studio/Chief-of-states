package fr.example.map;

import java.util.Collections;
import java.util.List;

/**
 * ADAPTER:
 * - te donne les pixels fill d’un canton
 * - te donne la liste de cantons à traiter
 *
 * Branche ça sur ton cache actuel (celui que tu utilises déjà pour le highlight des cantons).
 */
public final class CantonPixelsProvider {

    private CantonPixelsProvider() {}

    /**
     * Pixels (x,y) du fill du canton.
     * Format: List<int[]> où int[]{x,y}
     */
    public static List<int[]> getFillPixels(String cantonId) {
        // TODO: branche sur ton cache pixels cantons
        return Collections.emptyList();
    }

    /**
     * Liste de cantons à colorer.
     * Au début tu peux renvoyer "tous les cantons chargés".
     */
    public static List<String> getAllCantonIdsForOverlay() {
        // TODO: branche sur ton registry cantons
        return Collections.emptyList();
    }
}
