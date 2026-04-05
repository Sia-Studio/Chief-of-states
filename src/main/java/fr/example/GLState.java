package fr.example;

import org.lwjgl.opengl.GL11;

/**
 * Centralisation stricte des états OpenGL (pipeline fixe).
 *
 * RÈGLES :
 * - OpenGL est STATEFUL
 * - Toujours reset explicitement
 * - Toute texture DOIT être rendue avec glColor blanc
 */
public final class GLState {

    private GLState() {}

    // =========================
    // ALPHA
    // =========================
    public static void enableAlpha() {
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(
                GL11.GL_SRC_ALPHA,
                GL11.GL_ONE_MINUS_SRC_ALPHA
        );
    }

    public static void disableAlpha() {
        GL11.glDisable(GL11.GL_BLEND);
    }

    // =========================
    // TEXTURES
    // =========================
    /** À appeler AVANT tout rendu de texture */
    public static void prepareTextured() {
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1f, 1f, 1f, 1f); // 🔥 CRITIQUE (textures)
    }

    /**
     * ✅ Pour le TEXTE / NanoVG / rendu qui gère sa propre couleur.
     * - On ne force PAS glColor
     * - On laisse le backend (NanoVG) décider
     */
    public static void prepareForText() {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        // ne touche pas glColor
    }

    // =========================
    // COULEUR
    // =========================
    public static void resetColor() {
        GL11.glColor4f(1f, 1f, 1f, 1f);
    }

    // =========================
    // 2D SAFE SETUP
    // =========================
    public static void setup2D() {
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
    }
}
