// =======================================================
// CC — HighlightRenderer (nettoyage : retire le carré rouge debug)
// =======================================================
package fr.example.map;

import java.util.List;

import static org.lwjgl.opengl.GL11.*;

public final class HighlightRenderer {

    private HighlightRenderer() {}

    private static float time = 0f;

    public static void renderGlint(
            List<int[]> statePixels,
            List<int[]> cantonBorderPixels
    ) {
        if ((statePixels == null || statePixels.isEmpty())
                && (cantonBorderPixels == null || cantonBorderPixels.isEmpty())) {
            return;
        }

        time += 0.05f;

        float alpha =
                (float) ((Math.sin(time) + 1.0) * 0.25f + 0.1f);

        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        // GLINT BLANC — ÉTAT
        if (statePixels != null && !statePixels.isEmpty()) {
            glColor4f(1f, 1f, 1f, alpha);

            glBegin(GL_QUADS);
            for (int[] p : statePixels) {
                float x = p[0];
                float y = p[1];

                glVertex2f(x,     y);
                glVertex2f(x + 1, y);
                glVertex2f(x + 1, y + 1);
                glVertex2f(x,     y + 1);
            }
            glEnd();
        }

        // GLINT OR — BORDURES DE CANTON (CONTINU si getCantonBorderPixels est OK)
        if (cantonBorderPixels != null && !cantonBorderPixels.isEmpty()) {
            glColor4f(1f, 0.85f, 0.2f, alpha);

            glBegin(GL_QUADS);
            for (int[] p : cantonBorderPixels) {
                float x = p[0];
                float y = p[1];

                glVertex2f(x,     y);
                glVertex2f(x + 1, y);
                glVertex2f(x + 1, y + 1);
                glVertex2f(x,     y + 1);
            }
            glEnd();
        }

        // reset
        glColor4f(1f, 1f, 1f, 1f);
        glDisable(GL_BLEND);
        glEnable(GL_TEXTURE_2D);
    }
}
