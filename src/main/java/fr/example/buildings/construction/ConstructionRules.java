package fr.example.buildings.construction;

import fr.example.GameContext;
import fr.example.game.country.CountryRuntime;

/**
 * Règles de constructibilité pour colorer la carte.
 *
 * IMPORTANT: tu dois brancher les 3 méthodes "ADAPTER" sur ton moteur :
 * - getAllCantonIds()
 * - getCantonOwnerId(cantonId)
 * - isCantonConstructibleTerrain(cantonId)
 */
public final class ConstructionRules {

    private ConstructionRules() {}

    public enum TileColor {
        GREEN,  // constructible
        BLUE,   // chantier en cours
        GRAY,   // pas à nous
        RED     // non constructible
    }

    public static TileColor classifyCanton(String cantonId) {

        if (cantonId == null || cantonId.isBlank()) return TileColor.RED;

        CountryRuntime player = GameContext.getPlayerCountryOrNull();
        if (player == null) return TileColor.GRAY;

        // pas en mode construction => rien à overlay (mais on garde la logique si besoin)
        if (!ConstructionMode.isActive()) return TileColor.RED;

        // ownership
        String owner = getCantonOwnerId(cantonId);
        String playerId = safeCountryId(player);

        if (owner == null || playerId == null || !playerId.equals(owner)) {
            return TileColor.GRAY;
        }

        // chantier ?
        if (ConstructionQueueService.hasOngoing(player, cantonId)) {
            return TileColor.BLUE;
        }

        // terrain constructible ?
        if (!isCantonConstructibleTerrain(cantonId)) {
            return TileColor.RED;
        }

        return TileColor.GREEN;
    }

    // =================================================
    // ADAPTERS (A BRANCHER)
    // =================================================

    /** doit retourner l'id du pays propriétaire du canton (ex: "WAN") */
    public static String getCantonOwnerId(String cantonId) {
        // TODO: branche sur ton moteur (CantonRegistry/State->owner/etc)
        // valeur par défaut: "WAN" si tu veux tester vite => mais je laisse null pour éviter des erreurs logiques
        return null;
    }

    /** false pour ocean / non-constructible */
    public static boolean isCantonConstructibleTerrain(String cantonId) {
        // TODO: branche sur ton CantonType (ocean) ou rules spécifiques
        return true;
    }

    private static String safeCountryId(CountryRuntime c) {
        try {
            // si tu as getId()
            var m = c.getClass().getMethod("getId");
            Object v = m.invoke(c);
            return (v == null) ? null : v.toString();
        } catch (Exception ignored) {}

        // fallback courant : champ id public ?
        try {
            var f = c.getClass().getField("id");
            Object v = f.get(c);
            return (v == null) ? null : v.toString();
        } catch (Exception ignored) {}

        return null;
    }
}
