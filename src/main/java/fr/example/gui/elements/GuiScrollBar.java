// file: src/main/java/fr/example/gui/elements/GuiScrollBar.java
package fr.example.gui.elements;

import fr.example.gui.GuiContext;
import fr.example.gui.GuiManager;
import fr.example.gui.GuiOverlayManager;
import fr.example.gui.GuiScreen;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

/**
 * GuiScrollBar — scrollbar vertical (contrôle un offset scrollY en pixels).
 *
 * - bindKey : clé GuiContext qui stocke l'offset (STRING)
 * - targetId (optionnel) : id d'une GuiList pour calculer content/view sizes automatiquement
 *
 * Drag frame-based, capture unique.
 */
public final class GuiScrollBar extends GuiElement {

    private static String CAPTURE_OWNER = null;

    private String bindKey;   // ex: "market.list.scrollY"
    private String targetId;  // ex: "market_list"

    private boolean dragging = false;
    private float grabDy = 0f; // souris - knobTop

    public GuiScrollBar(String id) {
        super(id);
        this.visible = true;
    }

    @Override
    public boolean isInteractive() { return true; }

    // =================================================
    // PARSER API
    // =================================================
    public void setBind(String key) { this.bindKey = (key == null ? null : key.trim()); }
    public void setTarget(String id) { this.targetId = (id == null ? null : id.trim()); }

    public void copyRuntimeConfigFrom(GuiScrollBar src, int index) {
        if (src == null) return;
        this.bindKey = replaceIndex(src.bindKey, index);
        this.targetId = replaceIndex(src.targetId, index);
    }

    // =================================================
    // UPDATE
    // =================================================
    @Override
    public void update(long window) {
        if (!visible) return;
        if (window == 0) return;
        if (bindKey == null || bindKey.isBlank()) return;

        // mouse
        double[] cx = new double[1];
        double[] cy = new double[1];
        GLFW.glfwGetCursorPos(window, cx, cy);
        double[] fb = GuiManager.toFramebufferCoords(window, cx[0], cy[0]);
        double mx = fb[0];
        double my = fb[1];

        boolean down = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean over = isMouseOver(mx, my);

        // sizes
        Sizes s = resolveSizes();
        int maxOffset = Math.max(0, s.content - s.view);

        // clamp offset
        int offset = GuiContext.getInt(bindKey, 0);
        if (offset < 0) offset = 0;
        if (offset > maxOffset) offset = maxOffset;
        GuiContext.set(bindKey, String.valueOf(offset));

        // knob geometry
        Knob k = computeKnob(offset, maxOffset, s.view, s.content);

        // capture guard
        if (CAPTURE_OWNER != null && !id.equals(CAPTURE_OWNER) && down) return;

        if (!dragging) {
            if (down && over && !GuiContext.isMouseConsumed()) {
                CAPTURE_OWNER = id;
                dragging = true;
                GuiContext.consumeMouse();

                // si click sur knob => grabDy local, sinon jump
                if (my >= k.knobY && my <= k.knobY + k.knobH) {
                    grabDy = (float) (my - k.knobY);
                } else {
                    grabDy = k.knobH * 0.5f;
                    // jump vers click
                    setOffsetFromKnobTop((float) my - grabDy, maxOffset, k.trackTop, k.trackSpan);
                }
            }
        } else {
            GuiContext.consumeMouse();

            if (down) {
                setOffsetFromKnobTop((float) my - grabDy, maxOffset, k.trackTop, k.trackSpan);
            } else {
                dragging = false;
                if (id.equals(CAPTURE_OWNER)) CAPTURE_OWNER = null;
            }
        }
    }

    private void setOffsetFromKnobTop(float knobTop, int maxOffset, float trackTop, float trackSpan) {
        if (maxOffset <= 0) {
            GuiContext.set(bindKey, "0");
            return;
        }
        float t = (knobTop - trackTop) / Math.max(1f, trackSpan);
        if (t < 0f) t = 0f;
        if (t > 1f) t = 1f;

        int offset = Math.round(t * maxOffset);
        if (offset < 0) offset = 0;
        if (offset > maxOffset) offset = maxOffset;

        GuiContext.set(bindKey, String.valueOf(offset));
    }

    // =================================================
    // SIZE RESOLUTION
    // =================================================
    private Sizes resolveSizes() {
        int view = Math.max(0, this.height);
        int content = view;

        GuiList list = findTargetList();
        if (list != null) {
            int count = Math.max(0, list.getLastBuiltCount());
            int stepY = Math.max(1, list.getSlotHeight() + list.getSlotSpacingY());

            int cols = Math.max(0, list.getMaxXslot());
            if (cols > 0) {
                int rows = (int) Math.ceil(count / (double) Math.max(1, cols));
                content = Math.max(0, rows * stepY);
            } else {
                content = Math.max(0, count * stepY);
            }

            view = Math.max(0, list.getFinalHeight());
        }

        return new Sizes(view, content);
    }

    private GuiList findTargetList() {
        if (targetId == null || targetId.isBlank()) return null;

        // 1) tab actif
        if (GuiOverlayManager.hasActiveTab()) {
            GuiScreen tab = GuiOverlayManager.getActiveTab();
            if (tab != null) {
                var e = tab.findElement(targetId);
                if (e instanceof GuiList l) return l;
            }
        }

        // 2) current screen
        GuiScreen s = GuiManager.getCurrentScreen();
        if (s != null) {
            var e = s.findElement(targetId);
            if (e instanceof GuiList l) return l;
        }

        return null;
    }

    // =================================================
    // KNOB COMPUTE
    // =================================================
    private Knob computeKnob(int offset, int maxOffset, int view, int content) {
        int x = finalX;
        int y = finalY;
        int w = Math.max(1, width);
        int h = Math.max(1, height);

        float trackTop = y;
        float trackH = h;

        int knobH;
        if (content <= 0 || content <= view) {
            knobH = h;
        } else {
            float ratio = view / (float) content;
            knobH = Math.max(14, Math.round(h * ratio));
            if (knobH > h) knobH = h;
        }

        float span = Math.max(0f, trackH - knobH);

        float t = (maxOffset <= 0) ? 0f : (offset / (float) maxOffset);
        if (t < 0f) t = 0f;
        if (t > 1f) t = 1f;

        float knobY = trackTop + t * span;

        return new Knob(x, y, w, h, knobY, knobH, trackTop, span);
    }

    // =================================================
    // RENDER (OpenGL simple)
    // =================================================
    @Override
    public void render() {
        if (!visible) return;

        Sizes s = resolveSizes();
        int maxOffset = Math.max(0, s.content - s.view);
        int offset = GuiContext.getInt(bindKey, 0);
        if (offset < 0) offset = 0;
        if (offset > maxOffset) offset = maxOffset;

        Knob k = computeKnob(offset, maxOffset, s.view, s.content);

        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glBegin(GL11.GL_QUADS);

        // track
        GL11.glColor4f(0.22f, 0.22f, 0.22f, 0.85f);
        GL11.glVertex2f(k.x, k.y);
        GL11.glVertex2f(k.x + k.w, k.y);
        GL11.glVertex2f(k.x + k.w, k.y + k.h);
        GL11.glVertex2f(k.x, k.y + k.h);

        // knob
        if (dragging) GL11.glColor4f(0.95f, 0.95f, 0.95f, 1f);
        else GL11.glColor4f(0.80f, 0.80f, 0.80f, 1f);

        GL11.glVertex2f(k.x, k.knobY);
        GL11.glVertex2f(k.x + k.w, k.knobY);
        GL11.glVertex2f(k.x + k.w, k.knobY + k.knobH);
        GL11.glVertex2f(k.x, k.knobY + k.knobH);

        GL11.glEnd();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1f, 1f, 1f, 1f);

    }

    @Override
    public void renderNanoVG() {}

    @Override
    public void copyFrom(GuiElement src) {
        super.copyFrom(src);
        if (src instanceof GuiScrollBar sb) {
            this.bindKey = sb.bindKey;
            this.targetId = sb.targetId;
        }
    }

    private static String replaceIndex(String raw, int i) {
        if (raw == null) return null;
        return raw.replace("@i", String.valueOf(i));
    }

    private record Sizes(int view, int content) {}
    private record Knob(int x, int y, int w, int h,
                        float knobY, int knobH,
                        float trackTop, float trackSpan) {}
}