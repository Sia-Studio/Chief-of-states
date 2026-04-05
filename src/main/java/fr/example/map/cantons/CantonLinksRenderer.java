package fr.example.map.cantons;

import org.lwjgl.opengl.GL11;

import java.util.List;
import java.util.Map;

public final class CantonLinksRenderer {

    private CantonLinksRenderer() {}

    public static void renderLinks(
            Map<Integer, float[]> centers,
            List<int[]> highways,
            List<int[]> railways,
            List<int[]> subways
    ) {
        // Lignes au-dessus de la texture
        GL11.glDisable(GL11.GL_TEXTURE_2D);

        // 1 pixel
        GL11.glLineWidth(1f);

        // (optionnel) évite l’aspect “flou” : je conseille de laisser désactivé
        GL11.glDisable(GL11.GL_LINE_SMOOTH);

        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        // Autoroutes : gris
        drawPairs(centers, highways, 0xFF808080);

        // Rails : marron
        drawPairs(centers, railways, 0xFF6B4A2B);

        // Métro : #CCC5B5
        drawPairs(centers, subways, 0xFFCCC5B5);

        // reset
        GL11.glColor4f(1f, 1f, 1f, 1f);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
    }

    private static void drawPairs(
            Map<Integer, float[]> centers,
            List<int[]> pairs,
            int argb
    ) {
        if (pairs == null || pairs.isEmpty()) return;

        float r = ((argb >> 16) & 0xFF) / 255f;
        float g = ((argb >> 8)  & 0xFF) / 255f;
        float b = ( argb        & 0xFF) / 255f;
        float a = ((argb >> 24) & 0xFF) / 255f;

        GL11.glColor4f(r, g, b, a);

        GL11.glBegin(GL11.GL_LINES);

        for (int[] p : pairs) {
            if (p == null || p.length < 2) continue;

            float[] ca = centers.get(p[0]);
            float[] cb = centers.get(p[1]);
            if (ca == null || cb == null) continue;

            // centres en coords map (pixels de la carte)
            GL11.glVertex2f(ca[0], ca[1]);
            GL11.glVertex2f(cb[0], cb[1]);
        }

        GL11.glEnd();
    }
}

