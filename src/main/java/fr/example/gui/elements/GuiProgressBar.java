// file: src/main/java/fr/example/gui/elements/GuiProgressBar.java
package fr.example.gui.elements;

import fr.example.gui.GuiContext;
import org.lwjgl.opengl.GL11;

/**
 * GuiProgressBar — COS WM
 *
 * Élément non-interactif:
 * - progress (binding) => 0..1 OU 0..100 (auto-détect)
 * - color = "#RRGGBB" ou "#AARRGGBB" ou "RRGGBB" / "AARRGGBB"
 * - background optionnel (sinon gris translucide)
 */
public final class GuiProgressBar extends GuiElement {

    private String colorHex = "#33CC33";
    private String backgroundHex = "#44000000"; // gris sombre translucide
    private String progressBinding;             // ex: "@policy.np.@i.progress"
    private String borderHex = "#66000000";
    private boolean drawBorder = true;

    public GuiProgressBar(String id) {
        super(id);
    }

    // =========================
    // PARSER API
    // =========================
    public void setColor(String hex) {
        if (hex == null) return;
        String t = hex.trim();
        if (!t.isEmpty()) this.colorHex = t;
    }

    public void setBackground(String hex) {
        if (hex == null) return;
        String t = hex.trim();
        if (!t.isEmpty()) this.backgroundHex = t;
    }

    /** "value" dans le .gui */
    public void setValue(String binding) {
        if (binding == null) return;
        String t = binding.trim();
        this.progressBinding = t.isEmpty() ? null : t;
    }

    public void setBorder(String hex) {
        if (hex == null) return;
        String t = hex.trim();
        if (!t.isEmpty()) this.borderHex = t;
    }

    public void setDrawBorder(boolean v) {
        this.drawBorder = v;
    }

    public String getColor() { return colorHex; }
    public String getBackground() { return backgroundHex; }
    public String getValue() { return progressBinding; }

    // =========================
    // COPY (GuiList.instantiate)
    // =========================
    @Override
    public void copyFrom(GuiElement src) {
        super.copyFrom(src);
        if (src instanceof GuiProgressBar b) {
            this.colorHex = b.colorHex;
            this.backgroundHex = b.backgroundHex;
            this.progressBinding = b.progressBinding;
            this.borderHex = b.borderHex;
            this.drawBorder = b.drawBorder;
        }
    }

    // =========================
    // RENDER
    // =========================
    @Override
    public void render() {
        if (!visible) return;

        float p = resolveProgress01();

        int x = finalX;
        int y = finalY;
        int w = Math.max(0, width);
        int h = Math.max(0, height);

        if (w <= 0 || h <= 0) return;

        // background
        float[] bg = parseHexToRGBA(backgroundHex);
        drawQuad(x, y, w, h, bg);

        // fill
        int fw = Math.max(0, Math.round(w * p));
        if (fw > 0) {
            float[] fg = parseHexToRGBA(colorHex);
            drawQuad(x, y, fw, h, fg);
        }

        // border
        if (drawBorder) {
            float[] bc = parseHexToRGBA(borderHex);
            drawRectBorder(x, y, w, h, bc);
        }
    }

    private float resolveProgress01() {
        if (progressBinding == null || progressBinding.isBlank()) return 0f;

        String raw = GuiContext.resolveInline(progressBinding);
        if (raw == null) return 0f;

        float v;
        try {
            v = Float.parseFloat(raw.trim());
        } catch (Exception e) {
            return 0f;
        }

        // auto-detect: 0..100 => percent
        if (v > 1.0001f) v = v / 100f;

        if (v < 0f) v = 0f;
        if (v > 1f) v = 1f;
        return v;
    }

    private static void drawQuad(int x, int y, int w, int h, float[] rgba) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(rgba[0], rgba[1], rgba[2], rgba[3]);

        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(x, y);
        GL11.glVertex2f(x + w, y);
        GL11.glVertex2f(x + w, y + h);
        GL11.glVertex2f(x, y + h);
        GL11.glEnd();

        GL11.glColor4f(1f, 1f, 1f, 1f);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
    }

    private static void drawRectBorder(int x, int y, int w, int h, float[] rgba) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(rgba[0], rgba[1], rgba[2], rgba[3]);

        GL11.glBegin(GL11.GL_LINE_LOOP);
        GL11.glVertex2f(x, y);
        GL11.glVertex2f(x + w, y);
        GL11.glVertex2f(x + w, y + h);
        GL11.glVertex2f(x, y + h);
        GL11.glEnd();

        GL11.glColor4f(1f, 1f, 1f, 1f);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
    }

    /**
     * Supports:
     * - "#RRGGBB"
     * - "#AARRGGBB"
     * - "RRGGBB"
     * - "AARRGGBB"
     */
    private static float[] parseHexToRGBA(String hex) {
        String s = (hex == null) ? "" : hex.trim();
        if (s.startsWith("#")) s = s.substring(1);

        int a = 0xFF, r = 0x66, g = 0x66, b = 0x66; // default

        try {
            if (s.length() == 6) {
                int v = Integer.parseUnsignedInt(s, 16);
                r = (v >> 16) & 0xFF;
                g = (v >> 8) & 0xFF;
                b = (v) & 0xFF;
            } else if (s.length() == 8) {
                long v = Long.parseUnsignedLong(s, 16);
                a = (int) ((v >> 24) & 0xFF);
                r = (int) ((v >> 16) & 0xFF);
                g = (int) ((v >> 8) & 0xFF);
                b = (int) (v & 0xFF);
            }
        } catch (Exception ignored) {}

        return new float[] { r / 255f, g / 255f, b / 255f, a / 255f };
    }
}