// file: src/main/java/fr/example/gui/elements/GuiNationalProjectsTree.java
package fr.example.gui.elements;

import fr.example.gui.GuiContext;
import fr.example.gui.GuiManager;
import fr.example.gui.nationalprojects.NationalProjectsTreeDataset;
import fr.example.translations.TranslationManager;
import fr.example.ui.NanoVGRenderer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.nanovg.NVGColor;

import java.util.HashSet;
import java.util.Set;

import static org.lwjgl.nanovg.NanoVG.*;

public final class GuiNationalProjectsTree extends GuiElement {

    private static String CAPTURE_OWNER = null;

    private static final String UNKNOWN_ICON =
            "textures/national_projects/unknown_national_project.png";

    // HOI4-like links
    private static final float LINK_STROKE = 2f;
    private static final float LINK_ALPHA = 0.35f;
    private static final float EPS = 0.5f;

    // Opposite marker
    private static final float OPP_STROKE = 3f;
    private static final float OPP_ALPHA = 0.90f;
    private static final float OPP_CROSS = 12f;

    // ✅ FIT SETTINGS
    private static final float FIT_MARGIN = 24f;   // marge interne dans le viewport
    private static final float MIN_SCALE = 0.12f;  // zoom-out max
    private static final float MAX_SCALE = 1.00f;  // ne pas zoom-in au-delà de 1

    private String datasetId = "national_projects.tree";

    // ✅ defaults alignés avec le .gui moderne
    private String scrollXKey = "np.tree.scrollX";
    private String scrollYKey = "np.tree.scrollY";

    // ✅ IMPORTANT: doit matcher le GAD (np.select.<id>)
    private String selectActionPrefix = "np.select.";

    // runtime
    private String hoveredNodeId = null;
    private String pressedNodeId = null;
    private boolean pressed = false;

    // computed each frame (render + pick)
    private float fitScale = 1f;
    private float centerOffsetX = 0f; // screen-space
    private float centerOffsetY = 0f; // screen-space

    public GuiNationalProjectsTree(String id) {
        super(id);
        this.visible = true;
    }

    @Override
    public boolean isInteractive() { return true; }

    // ---------------------------
    // Parser API
    // ---------------------------
    public void setDataset(String id) { this.datasetId = (id == null ? null : id.trim()); }
    public void setScrollX(String key) { this.scrollXKey = (key == null ? null : key.trim()); }
    public void setScrollY(String key) { this.scrollYKey = (key == null ? null : key.trim()); }
    public void setSelectActionPrefix(String p) { this.selectActionPrefix = (p == null ? null : p.trim()); }

    public int getContentWidth() {
        NationalProjectsTreeDataset ds = GuiContext.getDataset(datasetId);
        if (ds == null) return 0;
        return Math.max(0, ds.contentWidth);
    }

    public int getContentHeight() {
        NationalProjectsTreeDataset ds = GuiContext.getDataset(datasetId);
        if (ds == null) return 0;
        return Math.max(0, ds.contentHeight);
    }

    @Override
    public void update(long window) {
        if (!visible) return;
        if (window == 0) return;

        hoveredNodeId = computeHoveredNodeId(window);

        // tooltip dynamique
        if (hoveredNodeId != null) {
            this.tooltipRaw = "@national_projects.node." + hoveredNodeId + ".tooltip";
        } else {
            this.tooltipRaw = null;
        }

        boolean down = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;

        // guard capture
        if (CAPTURE_OWNER != null && !id.equals(CAPTURE_OWNER) && down) {
            pressed = false;
            pressedNodeId = null;
            return;
        }

        if (!down) {
            // release
            if (pressed) {
                pressed = false;

                String rel = computeHoveredNodeId(window);
                if (pressedNodeId != null && pressedNodeId.equals(rel)) {
                    GuiContext.consumeMouse();
                    String trig = (selectActionPrefix == null ? "" : selectActionPrefix) + pressedNodeId;
                    if (!trig.isBlank()) {
                        GuiContext.triggerButton(trig);
                    }
                }
            }
            if (id.equals(CAPTURE_OWNER)) CAPTURE_OWNER = null;
            pressedNodeId = null;
            return;
        }

        // press
        if (!pressed && hoveredNodeId != null && !GuiContext.isMouseConsumed()) {
            CAPTURE_OWNER = id;
            pressed = true;
            pressedNodeId = hoveredNodeId;
            GuiContext.consumeMouse();
        } else if (pressed && id.equals(CAPTURE_OWNER)) {
            GuiContext.consumeMouse();
        }
    }

    private String computeHoveredNodeId(long window) {
        double[] cx = new double[1];
        double[] cy = new double[1];
        GLFW.glfwGetCursorPos(window, cx, cy);
        double[] fb = GuiManager.toFramebufferCoords(window, cx[0], cy[0]);
        float mx = (float) fb[0];
        float my = (float) fb[1];

        if (!isMouseOver(mx, my)) return null;

        NationalProjectsTreeDataset ds = GuiContext.getDataset(datasetId);
        if (ds == null || ds.nodes.isEmpty()) return null;

        // compute scale + centering for picking
        computeFitTransform(ds);

        // scroll in screen-space pixels (after scaling)
        float sx = GuiContext.getInt(scrollXKey, 0);
        float sy = GuiContext.getInt(scrollYKey, 0);
        float[] clamped = clampScroll(ds, sx, sy);
        sx = clamped[0];
        sy = clamped[1];

        // convert screen -> local viewport
        float lx = mx - finalX;
        float ly = my - finalY;

        // apply center offset
        lx -= centerOffsetX;
        ly -= centerOffsetY;

        // apply scroll (screen space)
        lx += sx;
        ly += sy;

        // apply inverse scale => world
        if (fitScale > 0f) {
            lx /= fitScale;
            ly /= fitScale;
        }

        // hit test in world space
        for (int i = ds.nodes.size() - 1; i >= 0; i--) {
            NationalProjectsTreeDataset.Node n = ds.nodes.get(i);
            if (n == null || !n.visible) continue;

            float nw = Math.max(1f, n.w);
            float nh = Math.max(1f, n.h);

            if (lx >= n.x && lx <= (n.x + nw) && ly >= n.y && ly <= (n.y + nh)) {
                return n.id;
            }
        }
        return null;
    }

    @Override public void render() {}

    @Override
    public void renderNanoVG() {
        if (!visible) return;

        NationalProjectsTreeDataset ds = GuiContext.getDataset(datasetId);

        long vg = NanoVGRenderer.getContext();
        if (vg == 0) return;

        NVGColor col = NVGColor.calloc();

        if (ds == null) {
            col.free();
            return;
        }

        // compute fit + center
        computeFitTransform(ds);

        // read scroll (screen-space)
        float sx = GuiContext.getInt(scrollXKey, 0);
        float sy = GuiContext.getInt(scrollYKey, 0);

        // clamp + writeback (keeps scrollbars stable)
        float[] clamped = clampScroll(ds, sx, sy);
        sx = clamped[0];
        sy = clamped[1];
        if ((int)sx != GuiContext.getInt(scrollXKey, 0)) GuiContext.set(scrollXKey, Integer.toString((int) sx));
        if ((int)sy != GuiContext.getInt(scrollYKey, 0)) GuiContext.set(scrollYKey, Integer.toString((int) sy));

        nvgSave(vg);

        // ✅ clip sur viewport réel (width/height)
        nvgResetScissor(vg);
        nvgScissor(vg, finalX, finalY, width, height);

        // ✅ Transform pipeline:
        // 1) go to viewport origin
        nvgTranslate(vg, finalX, finalY);
        // 2) apply centering (screen-space)
        nvgTranslate(vg, centerOffsetX, centerOffsetY);
        // 3) apply scroll (screen-space)
        nvgTranslate(vg, -sx, -sy);
        // 4) scale world->screen
        nvgScale(vg, fitScale, fitScale);

        // ===== Lines (requires) orthogonal (WORLD coords)
        for (NationalProjectsTreeDataset.Edge e : ds.edges) {
            if (e == null) continue;

            NationalProjectsTreeDataset.Node a = ds.findNode(e.fromId);
            NationalProjectsTreeDataset.Node b = ds.findNode(e.toId);
            if (a == null || b == null) continue;
            if (!a.visible || !b.visible) continue;

            float ax = a.x;
            float ay = a.y;
            float aw = Math.max(1f, a.w);
            float ah = Math.max(1f, a.h);

            float bx = b.x;
            float by = b.y;
            float bw = Math.max(1f, b.w);

            float sxp = ax + aw * 0.5f;
            float syp = ay + ah;

            float exp = bx + bw * 0.5f;
            float eyp = by;

            float midY = syp + (eyp - syp) * 0.5f;

            nvgStrokeWidth(vg, LINK_STROKE);
            nvgRGBAf(1f, 1f, 1f, LINK_ALPHA, col);
            nvgStrokeColor(vg, col);

            nvgBeginPath(vg);
            nvgMoveTo(vg, sxp, syp);
            nvgLineTo(vg, sxp, midY);
            if (Math.abs(exp - sxp) > EPS) nvgLineTo(vg, exp, midY);
            nvgLineTo(vg, exp, eyp);
            nvgStroke(vg);
        }

        // ✅ Opposites
        renderOpposites(vg, col, ds);

        // ===== Nodes
        for (NationalProjectsTreeDataset.Node n : ds.nodes) {
            if (n == null || !n.visible) continue;

            float x = n.x;
            float y = n.y;
            float w = Math.max(1f, n.w);
            float h = Math.max(1f, n.h);

            float alpha = 1f;
            if (n.locked) alpha = 0.35f;
            else if (!n.available && !n.completed && !n.active) alpha = 0.55f;

            NanoVGRenderer.drawPanel(x, y, w, h, 0.70f * alpha);

            nvgBeginPath(vg);
            nvgRect(vg, x, y, w, h);
            nvgStrokeWidth(vg, 2f);

            if (n.completed)      nvgRGBAf(0.2f, 1f, 0.2f, 0.85f, col);
            else if (n.active)    nvgRGBAf(1f, 0.85f, 0.2f, 0.90f, col);
            else if (n.available) nvgRGBAf(1f, 1f, 1f, 0.60f, col);
            else                  nvgRGBAf(1f, 1f, 1f, 0.25f, col);

            nvgStrokeColor(vg, col);
            nvgStroke(vg);

            String icon = (n.icon == null ? "" : n.icon.trim());
            if (icon.isEmpty()) icon = UNKNOWN_ICON;

            float iconSize = Math.min(w, h) * 0.62f;
            float ix = x + (w - iconSize) * 0.5f;
            float iy = y + 8f;

            NanoVGRenderer.drawImage(ix, iy, iconSize, iconSize, icon, 1f * alpha);

            if (n.active) {
                float p = n.progress;
                if (p < 0f) p = 0f;
                if (p > 1f) p = 1f;

                float bh = 6f;
                float bx = x + 6f;
                float by = y + h - bh - 6f;
                float bw = w - 12f;

                nvgBeginPath(vg);
                nvgRect(vg, bx, by, bw, bh);
                nvgRGBAf(1f, 1f, 1f, 0.20f, col);
                nvgFillColor(vg, col);
                nvgFill(vg);

                nvgBeginPath(vg);
                nvgRect(vg, bx, by, bw * p, bh);
                nvgRGBAf(1f, 0.85f, 0.2f, 0.85f, col);
                nvgFillColor(vg, col);
                nvgFill(vg);
            }

            String name = (n.name == null ? "" : n.name.trim());
            if (!name.isEmpty()) {
                name = TranslationManager.trAuto(name);

                nvgFontSize(vg, 14f);
                nvgTextAlign(vg, NVG_ALIGN_CENTER | NVG_ALIGN_BOTTOM);
                nvgRGBAf(1f, 1f, 1f, 0.95f * alpha, col);
                nvgFillColor(vg, col);

                nvgText(vg, x + w * 0.5f, y + h - 10f, name);
            }
        }

        nvgRestore(vg);
        col.free();
    }

    // =========================================================
    // FIT / SCROLL
    // =========================================================

    private void computeFitTransform(NationalProjectsTreeDataset ds) {
        float vw = Math.max(1f, width);
        float vh = Math.max(1f, height);

        float cw = Math.max(1f, ds.contentWidth);
        float ch = Math.max(1f, ds.contentHeight);

        float availW = Math.max(1f, vw - FIT_MARGIN);
        float availH = Math.max(1f, vh - FIT_MARGIN);

        float sx = availW / cw;
        float sy = availH / ch;
        float s = Math.min(sx, sy);

        if (s > MAX_SCALE) s = MAX_SCALE;
        if (s < MIN_SCALE) s = MIN_SCALE;

        fitScale = s;

        float scaledW = cw * fitScale;
        float scaledH = ch * fitScale;

        centerOffsetX = (vw - scaledW) * 0.5f;
        centerOffsetY = (vh - scaledH) * 0.5f;

        if (centerOffsetX < 0f) centerOffsetX = 0f;
        if (centerOffsetY < 0f) centerOffsetY = 0f;
    }

    /**
     * Scroll en pixels écran (après scale).
     * Clamp pour éviter de "perdre" le contenu.
     */
    private float[] clampScroll(NationalProjectsTreeDataset ds, float sx, float sy) {
        float vw = Math.max(1f, width);
        float vh = Math.max(1f, height);

        float cw = Math.max(1f, ds.contentWidth) * fitScale;
        float ch = Math.max(1f, ds.contentHeight) * fitScale;

        float maxX = Math.max(0f, cw - vw);
        float maxY = Math.max(0f, ch - vh);

        if (sx < 0f) sx = 0f;
        if (sy < 0f) sy = 0f;
        if (sx > maxX) sx = maxX;
        if (sy > maxY) sy = maxY;

        return new float[]{sx, sy};
    }

    // =========================================================
    // OPPOSITES
    // =========================================================

    private void renderOpposites(long vg, NVGColor col, NationalProjectsTreeDataset ds) {
        if (ds == null || ds.nodes == null || ds.nodes.isEmpty()) return;

        Set<String> drawn = new HashSet<>();

        for (NationalProjectsTreeDataset.Node a : ds.nodes) {
            if (a == null || !a.visible) continue;

            String opp = (a.oppositeId == null) ? "" : a.oppositeId.trim();
            if (opp.isEmpty()) continue;

            String k1 = a.id + "||" + opp;
            String k2 = opp + "||" + a.id;
            if (drawn.contains(k1) || drawn.contains(k2)) continue;

            NationalProjectsTreeDataset.Node b = ds.findNode(opp);
            if (b == null || !b.visible) continue;

            drawn.add(k1);

            // horizontal only if same y
            if (a.y != b.y) continue;

            float ax = a.x;
            float ay = a.y;
            float aw = Math.max(1f, a.w);
            float ah = Math.max(1f, a.h);

            float bx = b.x;
            float bw = Math.max(1f, b.w);

            float lineY = ay + ah * 0.5f;

            float leftX = Math.min(ax, bx);
            float rightX = Math.max(ax + aw, bx + bw);

            float midX = leftX + (rightX - leftX) * 0.5f;

            nvgStrokeWidth(vg, OPP_STROKE);
            nvgRGBAf(1f, 0.1f, 0.1f, OPP_ALPHA, col);
            nvgStrokeColor(vg, col);

            nvgBeginPath(vg);
            nvgMoveTo(vg, leftX, lineY);
            nvgLineTo(vg, rightX, lineY);
            nvgStroke(vg);

            float c = OPP_CROSS;
            nvgBeginPath(vg);
            nvgMoveTo(vg, midX - c * 0.5f, lineY - c * 0.5f);
            nvgLineTo(vg, midX + c * 0.5f, lineY + c * 0.5f);
            nvgMoveTo(vg, midX - c * 0.5f, lineY + c * 0.5f);
            nvgLineTo(vg, midX + c * 0.5f, lineY - c * 0.5f);
            nvgStroke(vg);
        }
    }

    @Override
    public void copyFrom(GuiElement src) {
        super.copyFrom(src);
        if (src instanceof GuiNationalProjectsTree t) {
            this.datasetId = t.datasetId;
            this.scrollXKey = t.scrollXKey;
            this.scrollYKey = t.scrollYKey;
            this.selectActionPrefix = t.selectActionPrefix;
        }
    }
}