// file: src/main/java/fr/example/gui/elements/GuiHScrollBar.java
package fr.example.gui.elements;

import fr.example.gui.GuiContext;
import fr.example.gui.GuiManager;
import fr.example.gui.GuiOverlayManager;
import fr.example.gui.GuiScreen;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

import java.lang.reflect.Method;

/**
 * GuiHScrollBar — scrollbar horizontale (contrôle un offset scrollX en pixels).
 *
 * - bindKey : clé GuiContext qui stocke l'offset (STRING)
 * - targetId : id d'un élément (id dans le screen) pour calculer content/view sizes
 *
 * ✅ Compatible GuiNationalProjectsTree même si getContentWidth() n'existe pas
 * -> fallback par reflection / valeur safe.
 */
public final class GuiHScrollBar extends GuiElement {

    private static String CAPTURE_OWNER = null;

    private String bindKey;   // ex: "np.tree.scrollX"
    private String targetId;  // ex: "np.tree"

    private boolean dragging = false;
    private float grabDx = 0f; // souris - knobLeft

    public GuiHScrollBar(String id) {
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

                // click on knob => grab, else jump
                if (mx >= k.knobX && mx <= k.knobX + k.knobW) {
                    grabDx = (float) (mx - k.knobX);
                } else {
                    grabDx = k.knobW * 0.5f;
                    setOffsetFromKnobLeft((float) mx - grabDx, maxOffset, k.trackLeft, k.trackSpan);
                }
            }
        } else {
            GuiContext.consumeMouse();

            if (down) {
                setOffsetFromKnobLeft((float) mx - grabDx, maxOffset, k.trackLeft, k.trackSpan);
            } else {
                dragging = false;
                if (id.equals(CAPTURE_OWNER)) CAPTURE_OWNER = null;
            }
        }
    }

    private void setOffsetFromKnobLeft(float knobLeft, int maxOffset, float trackLeft, float trackSpan) {
        if (maxOffset <= 0) {
            GuiContext.set(bindKey, "0");
            return;
        }
        float t = (knobLeft - trackLeft) / Math.max(1f, trackSpan);
        if (t < 0f) t = 0f;
        if (t > 1f) t = 1f;

        int offset = Math.round(t * maxOffset);
        if (offset < 0) offset = 0;
        if (offset > maxOffset) offset = maxOffset;

        GuiContext.set(bindKey, String.valueOf(offset));
    }

    // =================================================
    // SIZE RESOLUTION (SAFE)
    // =================================================
    private Sizes resolveSizes() {

        // view = largeur de la scrollbar (par défaut)
        int view = Math.max(0, this.width);
        int content = view;

        GuiElement target = findTargetElement();
        if (target != null) {

            // view = largeur visible du target si possible
            int targetView = safeGetFinalWidth(target);
            if (targetView > 0) view = targetView;

            // content = largeur totale "monde" si le target expose qqchose
            // On tente plusieurs getters usuels par reflection.
            int cw = reflectInt(target, "getContentWidth");
            if (cw <= 0) cw = reflectInt(target, "getWorldWidth");
            if (cw <= 0) cw = reflectInt(target, "getCanvasWidth");
            if (cw <= 0) cw = reflectInt(target, "getTotalWidth");
            if (cw <= 0) {
                // fallback safe: 3x la view (scroll utile) ou au moins view
                cw = Math.max(view, view * 3);
            }

            content = Math.max(view, cw);
        }

        return new Sizes(view, content);
    }

    private static int safeGetFinalWidth(GuiElement e) {
        try {
            return Math.max(0, e.getFinalWidth());
        } catch (Throwable t) {
            return 0;
        }
    }

    private static int reflectInt(Object obj, String methodName) {
        if (obj == null) return 0;
        try {
            Method m = obj.getClass().getMethod(methodName);
            Object out = m.invoke(obj);
            if (out instanceof Number n) return n.intValue();
        } catch (Throwable ignored) {}
        return 0;
    }

    private GuiElement findTargetElement() {
        if (targetId == null || targetId.isBlank()) return null;

        if (GuiOverlayManager.hasActiveTab()) {
            GuiScreen tab = GuiOverlayManager.getActiveTab();
            if (tab != null) {
                GuiElement e = tab.findElement(targetId);
                if (e != null) return e;
            }
        }

        GuiScreen s = GuiManager.getCurrentScreen();
        if (s != null) return s.findElement(targetId);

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

        float trackLeft = x;
        float trackW = w;

        int knobW;
        if (content <= 0 || content <= view) {
            knobW = w;
        } else {
            float ratio = view / (float) content;
            knobW = Math.max(14, Math.round(w * ratio));
            if (knobW > w) knobW = w;
        }

        float span = Math.max(0f, trackW - knobW);

        float t = (maxOffset <= 0) ? 0f : (offset / (float) maxOffset);
        if (t < 0f) t = 0f;
        if (t > 1f) t = 1f;

        float knobX = trackLeft + t * span;

        return new Knob(x, y, w, h, knobX, knobW, trackLeft, span);
    }

    // =================================================
    // RENDER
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

        GL11.glVertex2f(k.knobX, k.y);
        GL11.glVertex2f(k.knobX + k.knobW, k.y);
        GL11.glVertex2f(k.knobX + k.knobW, k.y + k.h);
        GL11.glVertex2f(k.knobX, k.y + k.h);

        GL11.glEnd();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1f, 1f, 1f, 1f);
    }

    private record Sizes(int view, int content) {}
    private record Knob(int x, int y, int w, int h,
                        float knobX, int knobW,
                        float trackLeft, float trackSpan) {}
}
