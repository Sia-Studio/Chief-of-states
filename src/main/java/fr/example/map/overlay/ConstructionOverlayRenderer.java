package fr.example.map.overlay;

import fr.example.buildings.construction.ConstructionMode;
import fr.example.buildings.construction.ConstructionRules;
import fr.example.map.CantonPixelsProvider;

import java.util.List;

import static org.lwjgl.opengl.GL11.*;

/**
 * Overlay construction :
 * - Vert : constructible
 * - Bleu : chantier
 * - Gris : pas à nous
 * - Rouge : non constructible
 */
public final class ConstructionOverlayRenderer {

    private ConstructionOverlayRenderer() {}

    public static void render() {

        if (!ConstructionMode.isActive()) return;

        // on rend sur une liste de cantons "visibles"
        // -> pour l’instant: provider te renvoie tous ceux que tu veux afficher
        List<String> cantonIds = CantonPixelsProvider.getAllCantonIdsForOverlay();
        if (cantonIds == null || cantonIds.isEmpty()) return;

        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        for (String cid : cantonIds) {

            ConstructionRules.TileColor color = ConstructionRules.classifyCanton(cid);
            float[] rgba = rgba(color);

            List<int[]> pixels = CantonPixelsProvider.getFillPixels(cid);
            if (pixels == null || pixels.isEmpty()) continue;

            glColor4f(rgba[0], rgba[1], rgba[2], rgba[3]);

            glBegin(GL_QUADS);
            for (int[] p : pixels) {
                if (p == null || p.length < 2) continue;
                int x = p[0];
                int y = p[1];

                glVertex2f(x, y);
                glVertex2f(x + 1, y);
                glVertex2f(x + 1, y + 1);
                glVertex2f(x, y + 1);
            }
            glEnd();
        }

        glDisable(GL_BLEND);
        glColor4f(1f, 1f, 1f, 1f);
    }

    private static float[] rgba(ConstructionRules.TileColor c) {
        // alpha léger pour voir la carte dessous
        return switch (c) {
            case GREEN -> new float[]{0.2f, 0.9f, 0.2f, 0.35f};
            case BLUE  -> new float[]{0.2f, 0.4f, 0.9f, 0.35f};
            case GRAY  -> new float[]{0.4f, 0.4f, 0.4f, 0.35f};
            case RED   -> new float[]{0.9f, 0.2f, 0.2f, 0.35f};
        };
    }
}
