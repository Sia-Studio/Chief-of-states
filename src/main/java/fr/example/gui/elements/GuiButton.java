// file: src/main/java/fr/example/gui/elements/GuiButton.java
package fr.example.gui.elements;

import fr.example.gui.GuiContext;
import fr.example.gui.GuiManager;
import fr.example.gui.render.TextureManager;
import fr.example.translations.TranslationManager;
import fr.example.ui.ColoredNanoVGText;
import fr.example.ui.NanoVGRenderer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.lwjgl.nanovg.NanoVG.*;

public final class GuiButton extends GuiElement {

    private String text;
    private String background;

    private String action;
    private String rightClickAction;

    private Anchor textPosition = Anchor.CENTER;

    private boolean transparent = false;
    private String enabledBinding;

    private boolean hovered;
    private boolean pressed;

    private static GuiButton CAPTURE_OWNER = null;
    private boolean capturedThisPress = false;

    // RIGHT CLICK
    private static GuiButton RIGHT_CAPTURE_OWNER = null;
    private boolean rightPressed = false;
    private boolean capturedThisRightPress = false;

    private static final Pattern INLINE_BINDING =
            Pattern.compile("@([A-Za-z0-9_\\-.]+)");

    public GuiButton(String id) {
        super(id);
    }

    @Override
    public boolean isInteractive() {
        return true;
    }

    public static void resetGlobalCapture() {
        CAPTURE_OWNER = null;
        RIGHT_CAPTURE_OWNER = null;
    }

    public String getText() { return text; }
    public String getBackground() { return background; }
    public String getAction() { return action; }
    public String getRightClickAction() { return rightClickAction; }
    public Anchor getTextPosition() { return textPosition; }
    public boolean isTransparent() { return transparent; }
    public String getEnabledBinding() { return enabledBinding; }

    public void setText(String text) { this.text = text; }
    public void setBackground(String background) { this.background = background; }
    public void setAction(String action) { this.action = action; }
    public void setRightClickAction(String rightClickAction) { this.rightClickAction = rightClickAction; }

    public void setTextPosition(Anchor position) {
        this.textPosition = (position != null ? position : Anchor.CENTER);
    }

    public void setTransparent(boolean transparent) { this.transparent = transparent; }
    public void setEnabledBinding(String binding) { this.enabledBinding = binding; }

    private boolean evalEnabled() {
        if (enabledBinding == null) return true;
        String v = GuiContext.resolve(enabledBinding);
        return v == null || !"false".equalsIgnoreCase(v);
    }

    private boolean isVisibleByBinding() {
        if (visibleBinding == null || visibleBinding.isBlank()) return true;
        String v = GuiContext.resolve(visibleBinding);
        return v == null || !"false".equalsIgnoreCase(v);
    }

    private String resolveActionToTrigger(String rawAction, boolean fallbackToId) {

        boolean hasAction = (rawAction != null && !rawAction.isBlank());

        String raw = hasAction ? rawAction.trim() : (fallbackToId ? id : null);
        if (raw == null) return null;

        if (!hasAction && raw.contains("@")) {
            System.out.println("[BTN] id=" + id + " noAction contains @ => ignored");
            return null;
        }

        String v;

        if (raw.startsWith("@")) {
            v = GuiContext.resolve(raw);
            if (v == null || v.isBlank()) {
                System.out.println("[BTN] id=" + id + " action=" + raw + " -> resolved NULL/BLANK");
                return null;
            }
        } else {
            String fromCtx = GuiContext.get(raw);
            v = (fromCtx != null && !fromCtx.isBlank()) ? fromCtx : raw;
        }

        if (v == null) {
            System.out.println("[BTN] id=" + id + " action=" + raw + " -> v=null");
            return null;
        }

        for (int pass = 0; pass < 3; pass++) {
            String before = v;

            if (v.contains("@")) v = resolveInlineBindings(v);
            if (v == null) return null;

            if (v.startsWith("@")) {
                String vv = GuiContext.resolve(v);
                if (vv == null || vv.isBlank()) {
                    System.out.println("[BTN] id=" + id + " action=" + raw + " -> indirect " + v + " is NULL/BLANK");
                    return null;
                }
                v = vv;
            }

            if (v.equals(before)) break;
        }

        v = v.trim();
        if (v.isBlank()) {
            System.out.println("[BTN] id=" + id + " action=" + raw + " -> blank after trim");
            return null;
        }

        if (v.contains("@")) {
            System.out.println("[BTN] id=" + id + " action=" + raw + " -> still contains @ => " + v);
            return null;
        }

        System.out.println("[BTN] id=" + id + " action=" + raw + " -> TRIGGER=" + v);
        return v;
    }

    private String resolveLeftActionToTrigger() {
        return resolveActionToTrigger(action, true);
    }

    private String resolveRightActionToTrigger() {
        return resolveActionToTrigger(rightClickAction, false);
    }

    private static String resolveInlineBindings(String s) {
        if (s == null || s.isBlank()) return s;

        String out = s;
        for (int pass = 0; pass < 2; pass++) {
            Matcher m = INLINE_BINDING.matcher(out);
            StringBuffer sb = new StringBuffer();
            boolean changed = false;

            while (m.find()) {
                String key = m.group(1);
                String rep = GuiContext.get(key);
                if (rep != null && rep.startsWith("@")) {
                    rep = GuiContext.get(rep.substring(1));
                }
                if (rep == null) rep = "";
                changed = true;
                m.appendReplacement(sb, Matcher.quoteReplacement(rep));
            }
            m.appendTail(sb);

            if (!changed) break;
            out = sb.toString();
        }

        return out;
    }

    @Override
    public void update(long window) {

        if (!visible || !isVisibleByBinding() || !evalEnabled()) {
            if (CAPTURE_OWNER == this) CAPTURE_OWNER = null;
            if (RIGHT_CAPTURE_OWNER == this) RIGHT_CAPTURE_OWNER = null;

            hovered = false;
            pressed = false;
            rightPressed = false;
            capturedThisPress = false;
            capturedThisRightPress = false;
            return;
        }

        double[] mx = new double[1];
        double[] my = new double[1];
        GLFW.glfwGetCursorPos(window, mx, my);

        double[] fb = GuiManager.toFramebufferCoords(window, mx[0], my[0]);
        double fx = fb[0];
        double fy = fb[1];

        hovered = isMouseOver(fx, fy);

        boolean leftDown =
                GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT)
                        == GLFW.GLFW_PRESS;

        boolean rightDown =
                GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT)
                        == GLFW.GLFW_PRESS;

        updateLeft(leftDown);
        updateRight(rightDown);
    }

    private void updateLeft(boolean mouseDown) {

        if (!mouseDown) {

            if (pressed) {
                pressed = false;

                if (capturedThisPress) {
                    capturedThisPress = false;

                    GuiContext.consumeMouse();

                    if (CAPTURE_OWNER == this) CAPTURE_OWNER = null;

                    if (hovered) {
                        String trig = resolveLeftActionToTrigger();
                        if (trig != null && !trig.isBlank()) {
                            GuiContext.triggerButton(trig);
                        }
                    }
                    return;
                }
            }

            if (CAPTURE_OWNER == this) CAPTURE_OWNER = null;

            capturedThisPress = false;
            pressed = false;
            return;
        }

        if (CAPTURE_OWNER != null && CAPTURE_OWNER != this) {
            pressed = false;
            capturedThisPress = false;
            return;
        }

        if (CAPTURE_OWNER == null && hovered && !pressed) {
            CAPTURE_OWNER = this;
            pressed = true;
            capturedThisPress = true;

            GuiContext.consumeMouse();
            return;
        }

        if (CAPTURE_OWNER == this) {
            pressed = true;
            GuiContext.consumeMouse();
        }
    }

    private void updateRight(boolean mouseDown) {

        if (!mouseDown) {

            if (rightPressed) {
                rightPressed = false;

                if (capturedThisRightPress) {
                    capturedThisRightPress = false;

                    GuiContext.consumeMouse();

                    if (RIGHT_CAPTURE_OWNER == this) RIGHT_CAPTURE_OWNER = null;

                    if (hovered) {
                        String trig = resolveRightActionToTrigger();
                        if (trig != null && !trig.isBlank()) {
                            GuiContext.triggerButton(trig);
                        }
                    }
                    return;
                }
            }

            if (RIGHT_CAPTURE_OWNER == this) RIGHT_CAPTURE_OWNER = null;

            capturedThisRightPress = false;
            rightPressed = false;
            return;
        }

        if (RIGHT_CAPTURE_OWNER != null && RIGHT_CAPTURE_OWNER != this) {
            rightPressed = false;
            capturedThisRightPress = false;
            return;
        }

        // IMPORTANT:
        // on capture TOUJOURS le clic droit si la souris est sur le bouton,
        // même sans rightClickAction, pour empêcher la carte derrière de le recevoir.
        if (RIGHT_CAPTURE_OWNER == null && hovered && !rightPressed) {
            RIGHT_CAPTURE_OWNER = this;
            rightPressed = true;
            capturedThisRightPress = true;

            GuiContext.consumeMouse();
            return;
        }

        if (RIGHT_CAPTURE_OWNER == this) {
            rightPressed = true;
            GuiContext.consumeMouse();
        }
    }

    @Override
    public void render() {

        if (!visible) return;
        if (!isVisibleByBinding()) return;
        if (transparent) return;

        float shade = evalEnabled()
                ? (hovered ? 0.85f : 1f)
                : 0.45f;

        String bg = background != null ? GuiContext.resolve(background) : null;
        if (bg != null && bg.contains("@")) return;

        boolean textured = false;

        if (bg != null && !bg.isBlank()) {
            int tex = TextureManager.get(bg);
            if (tex != 0) {
                GL11.glEnable(GL11.GL_TEXTURE_2D);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
                textured = true;
            }
        }

        if (!textured) {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
        }

        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        GL11.glColor4f(shade, shade, shade, 1f);

        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0, 0); GL11.glVertex2f(finalX, finalY);
        GL11.glTexCoord2f(1, 0); GL11.glVertex2f(finalX + width, finalY);
        GL11.glTexCoord2f(1, 1); GL11.glVertex2f(finalX + width, finalY + height);
        GL11.glTexCoord2f(0, 1); GL11.glVertex2f(finalX, finalY + height);
        GL11.glEnd();

        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glColor4f(1f, 1f, 1f, 1f);
    }

    @Override
    public void renderNanoVG() {

        if (!visible) return;
        if (!isVisibleByBinding()) return;

        if (text == null || text.isBlank()) return;

        String resolved = GuiContext.resolve(text);
        if (resolved == null) return;

        resolved = resolved.trim();
        if (resolved.isEmpty()) return;
        if (resolved.contains("@")) return;

        resolved = TranslationManager.trAuto(resolved);

        long vg = NanoVGRenderer.getContext();

        nvgSave(vg);
        nvgResetScissor(vg);
        nvgScissor(vg, finalX, finalY, width, height);

        if (id != null && id.startsWith("advisors.choose_ministry.")) {

            org.lwjgl.nanovg.NVGColor black = org.lwjgl.nanovg.NVGColor.calloc();
            nvgRGBAf(0f, 0f, 0f, 1f, black);
            nvgFillColor(vg, black);

            nvgTextAlign(vg, NVG_ALIGN_MIDDLE | NVG_ALIGN_CENTER);
            nvgFontSize(vg, 14f);

            float tx = finalX + width * 0.5f;
            float ty = finalY + height * 0.5f;

            nvgText(vg, tx, ty, resolved);

            nvgRestore(vg);
            return;
        }

        ColoredNanoVGText.drawPositionButtonText(
                vg,
                resolved,
                finalX,
                finalY,
                width,
                height,
                14,
                textPosition
        );

        nvgRestore(vg);
    }
}