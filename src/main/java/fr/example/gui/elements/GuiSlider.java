// file: src/main/java/fr/example/gui/elements/GuiSlider.java
package fr.example.gui.elements;

import fr.example.gui.GuiContext;
import fr.example.gui.GuiManager;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

/**
 * GuiSlider — slider "valeur" (taxes, budget, etc.)
 *
 * - Drag souris (frame-based) : poll GLFW
 * - Bind dans GuiContext (STRING ONLY)
 * - Action (optionnel) : déclenchée pendant drag (au changement) + release
 *
 * ✅ Fix COS WM :
 * - min/max peuvent être des bindings "@..."
 * - min/max/value sont résolus à CHAQUE frame
 * - dispatch action au changement (pas spam)
 * - capture unique (owner) + consumeMouse() pendant drag
 */
public final class GuiSlider extends GuiElement {

    // capture globale (évite 2 sliders actifs)
    private static String CAPTURE_OWNER = null;

    // ✅ raw values (peuvent être "10" ou "@economy.tax.lower.min")
    private String minRaw = "0";
    private String maxRaw = "100";
    private String stepRaw = "1";

    /** clé GuiContext */
    private String bindKey;

    /** prefix action (optionnel) */
    private String action;

    // runtime
    private boolean dragging = false;
    private float dragGrabDx = 0f; // offset souris-knob (pour drag fluide)

    // anti-spam action pendant drag
    private String lastDispatchedValue = null;

    public GuiSlider(String id) {
        super(id);
        this.visible = true;
    }

    @Override
    public boolean isInteractive() { return true; }

    // =================================================
    // PARSER API
    // =================================================
    public void setMin(float v) { this.minRaw = String.valueOf(v); }
    public void setMax(float v) { this.maxRaw = String.valueOf(v); }
    public void setStep(float v) { this.stepRaw = String.valueOf(v <= 0f ? 1f : v); }

    // ✅ si ton GuiParser sait passer des strings (ex: "@key"), il peut appeler ça
    public void setMin(String v) { this.minRaw = safeRaw(v, "0"); }
    public void setMax(String v) { this.maxRaw = safeRaw(v, "100"); }
    public void setStep(String v) { this.stepRaw = safeRaw(v, "1"); }

    public void setBind(String key) { this.bindKey = (key == null ? null : key.trim()); }
    public void setAction(String a) { this.action = (a == null ? null : a.trim()); }

    /** utilisé par GuiList.instantiate pour remplacer @i si besoin */
    public void copyRuntimeConfigFrom(GuiSlider src, int index) {
        if (src == null) return;
        this.minRaw = replaceIndex(src.minRaw, index);
        this.maxRaw = replaceIndex(src.maxRaw, index);
        this.stepRaw = replaceIndex(src.stepRaw, index);

        this.bindKey = replaceIndex(src.bindKey, index);
        this.action = replaceIndex(src.action, index);
    }

    // =================================================
    // UPDATE (input frame-based)
    // =================================================
    @Override
    public void update(long window) {
        if (!visible) return;
        if (window == 0) return;

        // ✅ resolve min/max/step chaque frame (bindings)
        float min = resolveFloat(minRaw, 0f);
        float max = resolveFloat(maxRaw, 100f);
        float step = resolveFloat(stepRaw, 1f);
        if (step <= 0f) step = 1f;

        if (max < min) {
            float t = min;
            min = max;
            max = t;
        }

        // resync depuis bind (si pas dragging)
        float curValue = readValue(min);
        curValue = clamp(curValue, min, max);

        if (!dragging) {
            // IMPORTANT : si les lois changent min/max, on re-clamp et on réécrit
            float clamped = clamp(snap(curValue, min, max, step), min, max);
            if (Math.abs(clamped - curValue) > 0.0001f) {
                writeValue(clamped);
                curValue = clamped;
            }
        }

        // mouse pos
        double[] cx = new double[1];
        double[] cy = new double[1];
        GLFW.glfwGetCursorPos(window, cx, cy);
        double[] fb = GuiManager.toFramebufferCoords(window, cx[0], cy[0]);
        double mx = fb[0];
        double my = fb[1];

        boolean down = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean over = isMouseOver(mx, my);

        // si quelqu'un d'autre capture, on ne fait rien tant que bouton down
        if (CAPTURE_OWNER != null && !id.equals(CAPTURE_OWNER) && down) {
            return;
        }

        if (!dragging) {
            if (down && over && !GuiContext.isMouseConsumed()) {
                // capture
                CAPTURE_OWNER = id;
                dragging = true;
                GuiContext.consumeMouse();
                lastDispatchedValue = null;

                float knobX = knobCenterXForValue(curValue, min, max);
                dragGrabDx = (float) (mx - knobX);

                // update immédiat au click
                setValueFromMouse((float) mx - dragGrabDx, min, max, step, true);
            }
        } else {
            // dragging
            GuiContext.consumeMouse();

            if (down) {
                setValueFromMouse((float) mx - dragGrabDx, min, max, step, false);
            } else {
                // release
                dragging = false;
                if (id.equals(CAPTURE_OWNER)) CAPTURE_OWNER = null;

                // commit final (au cas où)
                if (action != null && !action.isBlank()) {
                    float v = clamp(readValue(min), min, max);
                    String out = formatValue(v);
                    GuiContext.triggerButton(action + "." + out);
                }

                lastDispatchedValue = null;
            }
        }
    }

    private void setValueFromMouse(float mouseX, float min, float max, float step, boolean forceDispatch) {
        float left = finalX;
        float right = finalX + Math.max(1, width);

        float t = (mouseX - left) / Math.max(1f, (right - left));
        if (t < 0f) t = 0f;
        if (t > 1f) t = 1f;

        float v = min + t * (max - min);
        v = snap(v, min, max, step);
        v = clamp(v, min, max);

        // bind (optimistic)
        writeValue(v);

        // action (au changement seulement)
        if (action != null && !action.isBlank()) {
            String out = formatValue(v);
            if (forceDispatch || lastDispatchedValue == null || !lastDispatchedValue.equals(out)) {
                lastDispatchedValue = out;
                GuiContext.triggerButton(action + "." + out);
            }
        }
    }

    // =================================================
    // VALUE HELPERS
    // =================================================
    private float resolveFloat(String raw, float def) {
        if (raw == null) return def;
        String r = raw.trim();
        if (r.isEmpty()) return def;

        // binding "@key"
        if (r.startsWith("@")) {
            String key = r.substring(1).trim();
            if (key.isEmpty()) return def;
            return GuiContext.getFloat(key, def);
        }

        try {
            return Float.parseFloat(r);
        } catch (Exception e) {
            return def;
        }
    }

    private float snap(float v, float min, float max, float step) {
        if (step <= 0f) return clamp(v, min, max);
        float snapped = Math.round((v - min) / step) * step + min;
        return clamp(snapped, min, max);
    }

    private float clamp(float v, float min, float max) {
        if (v < min) return min;
        if (v > max) return max;
        return v;
    }

    private float readValue(float defaultValue) {
        if (bindKey == null || bindKey.isBlank()) return defaultValue;
        return GuiContext.getFloat(bindKey, defaultValue);
    }

    private void writeValue(float v) {
        if (bindKey == null || bindKey.isBlank()) return;
        GuiContext.set(bindKey, formatValue(v));
    }

    private String formatValue(float v) {
        float r = Math.round(v);
        if (Math.abs(v - r) < 0.0001f) return String.valueOf((int) r);
        return String.valueOf(v);
    }

    private float knobCenterXForValue(float v, float min, float max) {
        float t = (max == min) ? 0f : ((v - min) / (max - min));
        if (t < 0f) t = 0f;
        if (t > 1f) t = 1f;
        return finalX + t * Math.max(1, width);
    }

    // =================================================
    // RENDER (OpenGL simple)
    // =================================================
    @Override
    public void render() {
        if (!visible) return;

        float min = resolveFloat(minRaw, 0f);
        float max = resolveFloat(maxRaw, 100f);
        if (max < min) { float t = min; min = max; max = t; }

        float v = clamp(readValue(min), min, max);

        float t = (max == min) ? 0f : ((v - min) / (max - min));
        if (t < 0f) t = 0f;
        if (t > 1f) t = 1f;

        int x = finalX;
        int y = finalY;
        int w = Math.max(1, width);
        int h = Math.max(1, height);

        int trackH = Math.max(4, h / 4);
        int trackY = y + h / 2 - trackH / 2;

        int knobW = Math.max(10, h);
        int knobH = Math.max(10, h);

        int knobX = (int) (x + t * w - knobW / 2);
        int knobY = y + h / 2 - knobH / 2;

        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glBegin(GL11.GL_QUADS);

        // track background
        GL11.glColor4f(0.25f, 0.25f, 0.25f, 0.9f);
        GL11.glVertex2f(x, trackY);
        GL11.glVertex2f(x + w, trackY);
        GL11.glVertex2f(x + w, trackY + trackH);
        GL11.glVertex2f(x, trackY + trackH);

        // fill
        GL11.glColor4f(0.55f, 0.55f, 0.55f, 0.95f);
        GL11.glVertex2f(x, trackY);
        GL11.glVertex2f(x + t * w, trackY);
        GL11.glVertex2f(x + t * w, trackY + trackH);
        GL11.glVertex2f(x, trackY + trackH);

        // knob
        if (dragging) GL11.glColor4f(0.95f, 0.95f, 0.95f, 1f);
        else GL11.glColor4f(0.85f, 0.85f, 0.85f, 1f);

        GL11.glVertex2f(knobX, knobY);
        GL11.glVertex2f(knobX + knobW, knobY);
        GL11.glVertex2f(knobX + knobW, knobY + knobH);
        GL11.glVertex2f(knobX, knobY + knobH);

        GL11.glEnd();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1f, 1f, 1f, 1f);

    }

    @Override
    public void renderNanoVG() {
        // optionnel (migration NanoVG plus tard)
    }

    // =================================================
    // CLONE SUPPORT
    // =================================================
    @Override
    public void copyFrom(GuiElement src) {
        super.copyFrom(src);
        if (src instanceof GuiSlider s) {
            this.minRaw = s.minRaw;
            this.maxRaw = s.maxRaw;
            this.stepRaw = s.stepRaw;
            this.bindKey = s.bindKey;
            this.action = s.action;
        }
    }

    // =================================================
    // UTILS
    // =================================================
    private static String replaceIndex(String raw, int i) {
        if (raw == null) return null;
        return raw.replace("@i", String.valueOf(i));
    }

    private static String safeRaw(String v, String def) {
        if (v == null) return def;
        String r = v.trim();
        return r.isEmpty() ? def : r;
    }
}
