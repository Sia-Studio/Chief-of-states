// file: src/main/java/fr/example/ui/ScreenOverlayRenderer.java
package fr.example.ui;

import org.lwjgl.opengl.GL11;

public final class ScreenOverlayRenderer {

    private ScreenOverlayRenderer() {}

    /**
     * Dessine un filtre rouge semi-transparent
     * PAR-DESSUS LA MAP
     * PAR-DESSOUS LA GUI
     */
    public static void drawRedFilter(int w, int h) {

        // Sauvegarde états (simple & safe)
        boolean tex2d = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);

        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        GL11.glColor4f(1f, 0f, 0f, 0.35f);

        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(0, 0);
        GL11.glVertex2f(w, 0);
        GL11.glVertex2f(w, h);
        GL11.glVertex2f(0, h);
        GL11.glEnd();

        // reset
        GL11.glColor4f(1f, 1f, 1f, 1f);

        // restore
        if (!blend) GL11.glDisable(GL11.GL_BLEND);
        if (tex2d) GL11.glEnable(GL11.GL_TEXTURE_2D);
    }
}