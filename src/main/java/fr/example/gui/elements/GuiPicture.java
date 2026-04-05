package fr.example.gui.elements;

import fr.example.gui.GuiContext;
import fr.example.gui.render.TextureManager;

import static org.lwjgl.opengl.GL11.*;

public class GuiPicture extends GuiElement {

    private String source;

    public GuiPicture(String id) {
        super(id);
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getSource() {
        return source;
    }

    @Override
    public void render() {
        if (!visible || source == null) return;

        // =========================
        // ✅ Résolution safe (@key)
        // =========================
        String resolved = resolveSource(source);
        if (resolved == null || resolved.isBlank()) return;

        // si encore un @ -> pas résolu -> on ne dessine pas (mais surtout on ne casse pas)
        if (resolved.contains("@")) return;

        if (!TextureManager.exists(resolved)) return;

        // =========================
        // ✅ Sauvegarde état GL
        // =========================
        boolean wasBlend = glIsEnabled(GL_BLEND);
        boolean wasTex2D = glIsEnabled(GL_TEXTURE_2D);

        // (optionnel) sauvegarder la couleur courante
        float[] prevColor = new float[4];
        glGetFloatv(GL_CURRENT_COLOR, prevColor);

        try {
            glEnable(GL_BLEND);
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

            glEnable(GL_TEXTURE_2D);
            TextureManager.bind(resolved);

            glColor4f(1f, 1f, 1f, 1f);

            glBegin(GL_QUADS);
            glTexCoord2f(0f, 0f); glVertex2f(finalX, finalY);
            glTexCoord2f(1f, 0f); glVertex2f(finalX + width, finalY);
            glTexCoord2f(1f, 1f); glVertex2f(finalX + width, finalY + height);
            glTexCoord2f(0f, 1f); glVertex2f(finalX, finalY + height);
            glEnd();

        } catch (Throwable t) {
            System.err.println("[GUI][PICTURE][WARN] render failed src=" + resolved + " err=" + t);
        } finally {
            // =========================
            // ✅ Restore état GL
            // =========================
            glColor4f(prevColor[0], prevColor[1], prevColor[2], prevColor[3]);

            if (!wasTex2D) glDisable(GL_TEXTURE_2D);
            if (!wasBlend) glDisable(GL_BLEND);
        }
    }

    private static String resolveSource(String raw) {
        if (raw == null) return null;
        String s = raw.trim();
        if (s.isEmpty()) return null;

        // cas source="@population.spend.lower.0.icon"
        if (s.startsWith("@")) {
            String key = s.substring(1).trim();
            if (key.isEmpty()) return null;

            // ✅ le plus fiable : lire la valeur directement
            String v = GuiContext.getResolved(key);
            if (v == null) v = GuiContext.get(key);

            if (v == null) return null;
            v = v.trim();
            return v.isEmpty() ? null : v;
        }

        // sinon, on laisse tel quel (source statique)
        return s;
    }
}