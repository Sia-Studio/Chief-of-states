// file: src/main/java/fr/example/gui/elements/GuiList.java
package fr.example.gui.elements;

import fr.example.gui.GuiContext;
import fr.example.gui.parser.GuiListTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * GuiList — COS WM (STABLE/CLEAN)
 * - list verticale (slot_height + slot_spacing_y)
 * - grid optionnel via maxXslot (+ slot_width + slot_spacing_x)
 * - count = "12" ou "@key" ou "key"
 *
 * ✅ scroll_y = "key" (binding) -> offset vertical en pixels
 * ✅ scroll_x = "key" (binding) -> offset horizontal en pixels (NEW)
 *
 * ✅ FIX IMPORTANT:
 * - si height <= 0 => pas de culling (sinon seul le slot 0 apparaît)
 *
 * ✅ FIX CRITIQUE:
 * - scrollY fonctionne AUSSI en mode GRID (maxXslot)
 * - scrollX fonctionne AUSSI en mode GRID (maxXslot) (NEW)
 *
 * ✅ BONUS:
 * - "horizontal list" possible sans grid via scroll_x + slot_width (NEW)
 */
public final class GuiList extends GuiElement {

    // CONFIG
    private int slotHeight = 20;
    private int slotSpacingY = 0;

    private int slotSpacingX = 0;
    private int slotWidth = 0;

    private int maxSlots = 50;

    private int maxXslot = 0;
    private int maxYslot = 0;

    /** peut être "12" ou "@buildings.rows.count" ou "buildings.rows.count" */
    private String countBinding;

    /** scroll binding (pixels) */
    private String scrollYBinding;

    /** ✅ NEW: scroll X binding (pixels) */
    private String scrollXBinding;

    private GuiListTemplate template;

    // RUNTIME
    private final List<GuiBlock> slotRoots = new ArrayList<>();
    private int lastBuiltCount = -1;

    public GuiList(String id) {
        super(id);
        this.visible = true;
    }

    // =================================================
    // PARSER API
    // =================================================
    public void setTemplate(GuiListTemplate template) {
        this.template = template;
        this.lastBuiltCount = -1;
    }

    public GuiListTemplate getTemplate() { return template; }

    public void setSlotHeight(int h) { this.slotHeight = Math.max(0, h); this.lastBuiltCount = -1; }
    public void setSlotSpacingY(int s) { this.slotSpacingY = Math.max(0, s); this.lastBuiltCount = -1; }
    public void setSlotSpacing(int s) { setSlotSpacingY(s); }

    public void setSlotSpacingX(int s) { this.slotSpacingX = Math.max(0, s); this.lastBuiltCount = -1; }
    public void setSlotWidth(int w) { this.slotWidth = Math.max(0, w); this.lastBuiltCount = -1; }

    public void setMaxSlots(int m) { this.maxSlots = Math.max(0, m); this.lastBuiltCount = -1; }
    public void setMaxslot(int m) { setMaxSlots(m); }

    public void setMaxXslot(int v) { this.maxXslot = Math.max(0, v); this.lastBuiltCount = -1; }
    public void setMaxYslot(int v) { this.maxYslot = Math.max(0, v); this.lastBuiltCount = -1; }

    public void setCount(int c) {
        this.countBinding = String.valueOf(Math.max(0, c));
        this.lastBuiltCount = -1;
    }

    public void setCountBinding(String binding) {
        this.countBinding = (binding == null ? null : binding.trim());
        this.lastBuiltCount = -1;
    }

    /** scroll binding Y (pixels) */
    public void setScrollYBinding(String key) {
        this.scrollYBinding = (key == null ? null : key.trim());
    }
    public String getScrollYBinding() { return scrollYBinding; }

    /** ✅ NEW: scroll binding X (pixels) */
    public void setScrollXBinding(String key) {
        this.scrollXBinding = (key == null ? null : key.trim());
    }
    public String getScrollXBinding() { return scrollXBinding; }

    // getters utiles
    public int getMaxXslot() { return maxXslot; }
    public int getMaxYslot() { return maxYslot; }

    public int getSlotHeight() { return slotHeight; }
    public int getSlotSpacingY() { return slotSpacingY; }

    public int getSlotWidth() { return slotWidth; }
    public int getSlotSpacingX() { return slotSpacingX; }

    public int getLastBuiltCount() { return Math.max(0, lastBuiltCount); }

    @Override
    public boolean isInteractive() { return true; }

    // =================================================
    // UPDATE
    // =================================================
    @Override
    public void update(long window) {
        if (!visible) return;

        this.preUpdate();

        int wanted = resolveCount();
        if (maxSlots > 0) wanted = Math.min(wanted, maxSlots);

        if (wanted != lastBuiltCount) {
            rebuild(wanted);
            lastBuiltCount = wanted;
        }

        final int baseX = this.getLayoutFinalX();
        final int baseY = this.getLayoutFinalY();

        final boolean noCullY = (this.height <= 0);
        final boolean noCullX = (this.width <= 0);

        final int viewTop = baseY;
        final int viewBottom = baseY + Math.max(0, this.height);

        final int viewLeft = baseX;
        final int viewRight = baseX + Math.max(0, this.width);

        boolean gridMode = (maxXslot > 0);

        // =================================================
        // ✅ GRID MODE (avec scrollX + scrollY)
        // =================================================
        if (gridMode) {

            int shown = slotRoots.size();

            int cols = Math.max(1, maxXslot);
            int rows = (maxYslot > 0)
                    ? Math.max(1, maxYslot)
                    : (int) Math.ceil(shown / (double) cols);

            int maxGrid = cols * rows;
            shown = Math.min(shown, maxGrid);

            int autoW = Math.max(1, this.width / cols);
            int slotW = (slotWidth > 0) ? slotWidth : autoW;

            int stepX = slotW + slotSpacingX;
            int stepY = slotHeight + slotSpacingY;

            // scrollY
            int contentH = Math.max(0, rows * stepY);
            int viewH = Math.max(0, this.height);
            int maxScrollY = Math.max(0, contentH - viewH);

            int scrollY = 0;
            if (scrollYBinding != null && !scrollYBinding.isBlank()) {
                scrollY = GuiContext.getInt(scrollYBinding, 0);
                if (scrollY < 0) scrollY = 0;
                if (scrollY > maxScrollY) scrollY = maxScrollY;
                GuiContext.set(scrollYBinding, String.valueOf(scrollY));
            }

            // ✅ scrollX
            int contentW = Math.max(0, cols * stepX);
            int viewW = Math.max(0, this.width);
            int maxScrollX = Math.max(0, contentW - viewW);

            int scrollX = 0;
            if (scrollXBinding != null && !scrollXBinding.isBlank()) {
                scrollX = GuiContext.getInt(scrollXBinding, 0);
                if (scrollX < 0) scrollX = 0;
                if (scrollX > maxScrollX) scrollX = maxScrollX;
                GuiContext.set(scrollXBinding, String.valueOf(scrollX));
            }

            for (int i = 0; i < shown; i++) {
                GuiBlock slotRoot = slotRoots.get(i);
                if (slotRoot == null) continue;

                int col = i % cols;
                int row = i / cols;

                int localX = col * stepX - scrollX;
                int localY = row * stepY - scrollY;

                int absX = baseX + localX;
                int absY = baseY + localY;

                boolean inView = (noCullY || ((absY + slotHeight) >= viewTop && absY <= viewBottom))
                        && (noCullX || ((absX + slotW) >= viewLeft && absX <= viewRight));

                slotRoot.visible = inView;
                if (!inView) continue;

                slotRoot.setParentOffset(baseX, baseY);
                slotRoot.x = localX;
                slotRoot.y = localY;

                slotRoot.width = slotW;
                slotRoot.height = slotHeight;

                slotRoot.preUpdate();
                slotRoot.update(window);
                slotRoot.postUpdate();
            }

            for (int i = shown; i < slotRoots.size(); i++) {
                GuiBlock slotRoot = slotRoots.get(i);
                if (slotRoot != null) slotRoot.visible = false;
            }

            return;
        }

        // =================================================
        // ✅ HORIZONTAL LIST MODE (sans grid) : scroll_x + slot_width
        // =================================================
        boolean horizontalListMode = (scrollXBinding != null && !scrollXBinding.isBlank() && slotWidth > 0);

        if (horizontalListMode) {
            int slotW = Math.max(1, slotWidth);
            int stepX = slotW + slotSpacingX;

            int contentW = Math.max(0, wanted * stepX);
            int viewW = Math.max(0, this.width);
            int maxScrollX = Math.max(0, contentW - viewW);

            int scrollX = GuiContext.getInt(scrollXBinding, 0);
            if (scrollX < 0) scrollX = 0;
            if (scrollX > maxScrollX) scrollX = maxScrollX;
            GuiContext.set(scrollXBinding, String.valueOf(scrollX));

            for (int i = 0; i < slotRoots.size(); i++) {
                GuiBlock slotRoot = slotRoots.get(i);
                if (slotRoot == null) continue;

                int localX = i * stepX - scrollX;
                int absX = baseX + localX;

                boolean inView = noCullX || ((absX + slotW) >= viewLeft && absX <= viewRight);
                slotRoot.visible = inView;
                if (!inView) continue;

                slotRoot.setParentOffset(baseX, baseY);
                slotRoot.x = localX;
                slotRoot.y = 0;

                slotRoot.width = slotW;
                slotRoot.height = slotHeight;

                slotRoot.preUpdate();
                slotRoot.update(window);
                slotRoot.postUpdate();
            }

            return;
        }

        // =================================================
        // LIST MODE (vertical) : scroll_y
        // =================================================
        int scrollY = 0;

        int stepY = slotHeight + slotSpacingY;
        int contentH = Math.max(0, wanted * stepY);
        int viewH = Math.max(0, this.height);

        int maxScroll = Math.max(0, contentH - viewH);

        if (scrollYBinding != null && !scrollYBinding.isBlank()) {
            scrollY = GuiContext.getInt(scrollYBinding, 0);
            if (scrollY < 0) scrollY = 0;
            if (scrollY > maxScroll) scrollY = maxScroll;
            GuiContext.set(scrollYBinding, String.valueOf(scrollY));
        }

        for (int i = 0; i < slotRoots.size(); i++) {
            GuiBlock slotRoot = slotRoots.get(i);
            if (slotRoot == null) continue;

            int localY = i * stepY - scrollY;
            int absY = baseY + localY;

            boolean inView = noCullY || ((absY + slotHeight) >= viewTop && absY <= viewBottom);

            slotRoot.visible = inView;
            if (!inView) continue;

            slotRoot.setParentOffset(baseX, baseY);
            slotRoot.x = 0;
            slotRoot.y = localY;

            slotRoot.width = this.width;
            slotRoot.height = slotHeight;

            slotRoot.preUpdate();
            slotRoot.update(window);
            slotRoot.postUpdate();
        }
    }

    // =================================================
    // RENDER
    // =================================================
    @Override
    public void render() {
        if (!visible) return;

        // Si width/height <= 0 -> pas de scissor (ex: horizontal list non bornée)
        if (this.width <= 0 || this.height <= 0) {
            for (GuiBlock slotRoot : slotRoots) renderDeep(slotRoot);
            return;
        }

        boolean wasEnabled = org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST);
        int[] prevBox = new int[4];
        org.lwjgl.opengl.GL11.glGetIntegerv(org.lwjgl.opengl.GL11.GL_SCISSOR_BOX, prevBox);

        int[] vp = new int[4];
        org.lwjgl.opengl.GL11.glGetIntegerv(org.lwjgl.opengl.GL11.GL_VIEWPORT, vp);
        int fbH = vp[3];

        int sx = this.finalX;
        int sy = fbH - (this.finalY + this.height);
        int sw = this.width;
        int sh = this.height;

        if (sw < 0) sw = 0;
        if (sh < 0) sh = 0;

        org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST);
        org.lwjgl.opengl.GL11.glScissor(sx, sy, sw, sh);

        for (GuiBlock slotRoot : slotRoots) {
            renderDeep(slotRoot);
        }

        org.lwjgl.opengl.GL11.glScissor(prevBox[0], prevBox[1], prevBox[2], prevBox[3]);
        if (!wasEnabled) {
            org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST);
        }
    }

    private void renderDeep(GuiElement e) {
        if (e == null || !e.isVisible()) return;

        e.render();

        if (e instanceof GuiBlock b) {
            for (GuiElement c : b.getChildren()) renderDeep(c);
        } else if (e instanceof GuiGhost g) {
            for (GuiElement c : g.getChildren()) renderDeep(c);
        }
    }

    @Override
    public void renderNanoVG() {
        if (!visible) return;
        for (GuiBlock slotRoot : slotRoots) {
            renderNanoVGDeep(slotRoot);
        }
    }

    private void renderNanoVGDeep(GuiElement e) {
        if (e == null || !e.isVisible()) return;

        e.renderNanoVG();

        if (e instanceof GuiBlock b) {
            for (GuiElement c : b.getChildren()) renderNanoVGDeep(c);
        } else if (e instanceof GuiGhost g) {
            for (GuiElement c : g.getChildren()) renderNanoVGDeep(c);
        }
    }

    // =================================================
    // COUNT
    // =================================================
    private int resolveCount() {
        if (countBinding == null) return 0;

        String raw = countBinding.trim();
        if (raw.isEmpty()) return 0;

        Integer lit = tryParseInt(raw);
        if (lit != null) return Math.max(0, lit);

        String key = raw.startsWith("@") ? raw.substring(1) : raw;

        String v = GuiContext.get(key);
        if (v == null) return 0;

        Integer out = tryParseInt(v.trim());
        return Math.max(0, out == null ? 0 : out);
    }

    private static Integer tryParseInt(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception ignored) {
            return null;
        }
    }

    // =================================================
    // REBUILD
    // =================================================
    private void rebuild(int count) {
        slotRoots.clear();
        if (template == null) return;

        List<GuiElement> protos = template.getChildren();
        if (protos == null || protos.isEmpty()) return;

        for (int i = 0; i < count; i++) {
            GuiBlock slotRoot = new GuiBlock(id + ".slot." + i);
            slotRoot.visible = true;

            for (GuiElement proto : protos) {
                GuiElement child = instantiate(proto, i);
                slotRoot.add(child);
            }
            slotRoots.add(slotRoot);
        }
    }

    // =================================================
    // INSTANTIATE (DEEP CLONE + @i)
    // =================================================
    private GuiElement instantiate(GuiElement src, int index) {

        String newId = replaceIndex(src.getId(), index);

        GuiElement e;
        if (src instanceof GuiText) e = new GuiText(newId);
        else if (src instanceof GuiPicture) e = new GuiPicture(newId);
        else if (src instanceof GuiButton) e = new GuiButton(newId);
        else if (src instanceof GuiBlock) e = new GuiBlock(newId);
        else if (src instanceof GuiGhost) e = new GuiGhost(newId);
        else if (src instanceof GuiHalfDonut) e = new GuiHalfDonut(newId);
        else if (src instanceof GuiPartyColor) e = new GuiPartyColor(newId);
        else if (src instanceof GuiSlider) e = new GuiSlider(newId);
        else if (src instanceof GuiScrollBar) e = new GuiScrollBar(newId);
        else if (src instanceof GuiProgressBar) e = new GuiProgressBar(newId);
        else throw new IllegalStateException("Unsupported GuiElement in GuiList: " + src.getClass());

        e.copyFrom(src);

        e.x = src.x;
        e.y = src.y;
        e.width = src.width;
        e.height = src.height;

        e.relativeWidth = src.relativeWidth;
        e.relativeHeight = src.relativeHeight;
        e.widthPercent = src.widthPercent;
        e.heightPercent = src.heightPercent;

        if (src.visibleBinding != null) {
            e.setVisibleBinding(replaceIndex(src.visibleBinding, index));
        }

        // TOOLTIP @i
        String tipRaw = src.getTooltipRaw();
        if (tipRaw != null && !tipRaw.isBlank()) {
            e.setTooltip(replaceIndex(tipRaw, index));
        }

        if (e instanceof GuiText t && src instanceof GuiText s) {
            t.setText(replaceIndex(s.getValue(), index));
            t.setSize(s.getSize());
            t.setMaxWidth(s.getMaxWidth());
        }

        if (e instanceof GuiPicture p && src instanceof GuiPicture s) {
            p.setSource(replaceIndex(s.getSource(), index));
        }

        if (e instanceof GuiButton b && src instanceof GuiButton s) {
            b.setText(replaceIndex(s.getText(), index));
            b.setBackground(replaceIndex(s.getBackground(), index));
            b.setTransparent(s.isTransparent());
            b.setTextPosition(s.getTextPosition());
            b.setEnabledBinding(replaceIndex(s.getEnabledBinding(), index));
            b.setAction(replaceIndex(s.getAction(), index));
        }

        if (e instanceof GuiSlider sl && src instanceof GuiSlider ss) {
            sl.copyRuntimeConfigFrom(ss, index);
        }
        if (e instanceof GuiScrollBar sb && src instanceof GuiScrollBar ssb) {
            sb.copyRuntimeConfigFrom(ssb, index);
        }

        if (e instanceof GuiBlock nb && src instanceof GuiBlock sb) {
            for (GuiElement c : sb.getChildren()) nb.add(instantiate(c, index));
        } else if (e instanceof GuiGhost ng && src instanceof GuiGhost sg) {
            for (GuiElement c : sg.getChildren()) ng.add(instantiate(c, index));
        }

        return e;
    }

    private static String replaceIndex(String raw, int i) {
        if (raw == null) return null;
        return raw.replace("@i", String.valueOf(i));
    }

    // =================================================
    // HELPERS PUBLIC
    // =================================================
    public List<GuiBlock> getSlotRootsView() {
        return Collections.unmodifiableList(slotRoots);
    }
}