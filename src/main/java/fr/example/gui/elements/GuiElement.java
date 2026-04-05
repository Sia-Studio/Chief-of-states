// file: src/main/java/fr/example/gui/elements/GuiElement.java
package fr.example.gui.elements;

import fr.example.gui.GuiContext;
import fr.example.gui.GuiManager;

public abstract class GuiElement {

    public enum Anchor {
        LEFT_TOP, RIGHT_TOP, RIGHT_BOTTOM, LEFT_BOTTOM, CENTER
    }

    protected final String id;

    protected int x, y;
    protected int width, height;

    protected int finalX, finalY;

    protected boolean relativeWidth = false;
    protected boolean relativeHeight = false;
    protected float widthPercent = 0f;
    protected float heightPercent = 0f;

    /** offset layout donné par le parent (GuiBlock/Ghost/List) */
    protected int parentOffsetX = 0;
    protected int parentOffsetY = 0;

    /** offset écran (movable) donné par GuiScreen */
    protected int screenOffsetX = 0;
    protected int screenOffsetY = 0;

    protected boolean visible = true;
    protected String visibleBinding;

    protected boolean dragHandle = false;

    protected String tooltipRaw;

    protected Anchor anchor = Anchor.LEFT_TOP;

    protected GuiElement(String id) {
        this.id = (id == null ? "" : id);
    }

    // =================================================
    // GETTERS
    // =================================================
    public final String getId() { return id; }
    public final boolean isVisible() { return visible; }

    public final int getFinalX() { return finalX; }
    public final int getFinalY() { return finalY; }
    public final int getFinalWidth() { return width; }
    public final int getFinalHeight() { return height; }

    public final Anchor getAnchor() { return anchor; }

    public boolean isDragHandle() { return dragHandle; }

    public boolean hasTooltip() { return tooltipRaw != null && !tooltipRaw.isBlank(); }
    public String getTooltipRaw() { return tooltipRaw; }
    public String getTooltip() { return tooltipRaw; }

    // ✅ NEW: accès screenOffset (utile conteneurs)
    public final int getScreenOffsetX() { return screenOffsetX; }
    public final int getScreenOffsetY() { return screenOffsetY; }

    /**
     * ✅ NEW: coordonnées finales SANS movable.
     * Important: les enfants ont déjà screenOffset injecté,
     * donc les conteneurs doivent propager un offset layout-only.
     */
    public final int getLayoutFinalX() { return finalX - screenOffsetX; }
    public final int getLayoutFinalY() { return finalY - screenOffsetY; }

    /**
     * Compat historique : on retourne le TOTAL (layout + screen).
     */
    public final int getParentOffsetX() { return parentOffsetX + screenOffsetX; }
    public final int getParentOffsetY() { return parentOffsetY + screenOffsetY; }

    // =================================================
    // SETTERS
    // =================================================
    public void setX(int x) { this.x = x; }
    public void setY(int y) { this.y = y; }

    public void setWidth(int w) {
        this.width = Math.max(0, w);
        this.relativeWidth = false;
        this.widthPercent = 0f;
    }

    public void setHeight(int h) {
        this.height = Math.max(0, h);
        this.relativeHeight = false;
        this.heightPercent = 0f;
    }

    public void setWidthPercent(float p) {
        float v = clamp01(p);
        this.relativeWidth = true;
        this.widthPercent = v;
    }

    public void setHeightPercent(float p) {
        float v = clamp01(p);
        this.relativeHeight = true;
        this.heightPercent = v;
    }

    public void setAnchor(String a) { this.anchor = parseAnchor(a); }

    public void setVisible(boolean v) { this.visible = v; }

    public void setVisibleBinding(String b) {
        this.visibleBinding = (b == null ? null : b.trim());
    }

    public void setDragHandle(boolean v) { this.dragHandle = v; }

    /** offset parent/layout (conteneurs) */
    public void setParentOffset(int ox, int oy) {
        this.parentOffsetX = ox;
        this.parentOffsetY = oy;
    }

    /** offset écran/movable (GuiScreen) */
    public void setScreenOffset(int ox, int oy) {
        this.screenOffsetX = ox;
        this.screenOffsetY = oy;
    }

    public void setTooltip(String t) {
        this.tooltipRaw = (t == null ? null : t.trim());
    }

    // =================================================
    // COPY (GuiList.instantiate)
    // =================================================
    public void copyFrom(GuiElement src) {
        if (src == null) return;

        this.x = src.x;
        this.y = src.y;
        this.width = src.width;
        this.height = src.height;

        this.relativeWidth = src.relativeWidth;
        this.relativeHeight = src.relativeHeight;
        this.widthPercent = src.widthPercent;
        this.heightPercent = src.heightPercent;

        this.visible = src.visible;
        this.visibleBinding = src.visibleBinding;

        this.dragHandle = src.dragHandle;
        this.anchor = src.anchor;

        this.tooltipRaw = src.tooltipRaw;

        // runtime offsets réinjectés à chaque frame
        this.parentOffsetX = 0;
        this.parentOffsetY = 0;
        this.screenOffsetX = 0;
        this.screenOffsetY = 0;
    }

    // =================================================
    // UPDATE PIPELINE
    // =================================================
    public void preUpdate() {

        if (visibleBinding != null && !visibleBinding.isBlank()) {
            String r = GuiContext.resolve(visibleBinding);
            if (r != null) {
                String t = r.trim();
                if (!t.contains("@")) {
                    visible = !(t.equalsIgnoreCase("false") || t.equals("0"));
                }
            }
        }

        if (relativeWidth) {
            int w = Math.max(1, GuiManager.getWindowWidth());
            this.width = Math.max(0, Math.round(w * widthPercent));
        }
        if (relativeHeight) {
            int h = Math.max(1, GuiManager.getWindowHeight());
            this.height = Math.max(0, Math.round(h * heightPercent));
        }

        int winW = Math.max(1, GuiManager.getWindowWidth());
        int winH = Math.max(1, GuiManager.getWindowHeight());

        int ox = parentOffsetX + screenOffsetX;
        int oy = parentOffsetY + screenOffsetY;

        int baseX = this.x + ox;
        int baseY = this.y + oy;

        switch (anchor) {
            case RIGHT_TOP -> { finalX = (winW - width) + baseX; finalY = baseY; }
            case RIGHT_BOTTOM -> { finalX = (winW - width) + baseX; finalY = (winH - height) + baseY; }
            case LEFT_BOTTOM -> { finalX = baseX; finalY = (winH - height) + baseY; }
            case CENTER -> { finalX = ((winW - width) / 2) + baseX; finalY = ((winH - height) / 2) + baseY; }
            case LEFT_TOP -> { finalX = baseX; finalY = baseY; }
        }
    }

    public void postUpdate() {}
    public void update(long window) {}

    public boolean isMouseOver(double mx, double my) {
        if (!visible) return false;
        return mx >= finalX && mx <= (finalX + width)
                && my >= finalY && my <= (finalY + height);
    }

    public boolean isInteractive() { return false; }
    public boolean isHitTestable() { return isInteractive(); }
    public boolean handleClick(double mx, double my) { return false; }

    public void render() {}
    public void renderNanoVG() {}

    private static float clamp01(float p) {
        float v = p;
        if (Float.isNaN(v) || Float.isInfinite(v)) v = 0f;
        if (v < 0f) v = 0f;
        if (v > 1f) v = 1f;
        return v;
    }

    private static Anchor parseAnchor(String raw) {
        if (raw == null) return Anchor.LEFT_TOP;
        String s = raw.trim();
        if (s.isEmpty()) return Anchor.LEFT_TOP;

        s = s.toUpperCase()
                .replace('-', '_')
                .replace(' ', '_');

        return switch (s) {
            case "RIGHT_TOP" -> Anchor.RIGHT_TOP;
            case "RIGHT_BOTTOM" -> Anchor.RIGHT_BOTTOM;
            case "LEFT_BOTTOM" -> Anchor.LEFT_BOTTOM;
            case "CENTER", "MIDDLE" -> Anchor.CENTER;
            default -> Anchor.LEFT_TOP;
        };
    }
}