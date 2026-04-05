package fr.example.gui;

import fr.example.gui.elements.GuiBlock;
import fr.example.gui.elements.GuiElement;
import fr.example.gui.elements.GuiGhost;
import fr.example.gui.elements.GuiList;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * GuiScreen — COS WM (STABLE)
 *
 * Rôles :
 * - Contient les éléments racine
 * - Update/render récursif (Block/Ghost + List slots runtime)
 * - Hit-test interactif (pour isMouseOverGui)
 * - Tooltip hit-test (findTooltipAt)
 * - Movable : drag écran si movable=true (optionnel via parser)
 */
public final class GuiScreen {

    private final String id;
    private final List<GuiElement> elements = new ArrayList<>();

    private boolean active = true;
    private boolean blocksMapInput = false;

    // movable / drag
    private boolean movable = false;
    private boolean dragging = false;
    private int dragStartMouseX, dragStartMouseY;
    private int dragStartOffX, dragStartOffY;

    // offset appliqué à TOUT l’écran (drag)
    private int screenOffsetX = 0;
    private int screenOffsetY = 0;

    public GuiScreen(String id) {
        this.id = id;
    }

    // =================================================
    // BASIC API
    // =================================================
    public String getId() { return id; }

    public void addElement(GuiElement e) {
        if (e == null) return;
        elements.add(e);
    }

    public List<GuiElement> getElementsView() {
        return Collections.unmodifiableList(elements);
    }

    public void setActive(boolean a) { this.active = a; }
    public boolean isActive() { return active; }

    public void setBlocksMapInput(boolean b) { this.blocksMapInput = b; }
    public boolean blocksMapInput() { return blocksMapInput; }

    public void setMovable(boolean m) { this.movable = m; }
    public boolean isMovable() { return movable; }

    public void onOpen() {}
    public void onClose() {}

    // =================================================
    // FIND ELEMENT (utile pour ScrollBar target, etc.)
    // =================================================
    public GuiElement findElement(String elementId) {
        if (elementId == null || elementId.isBlank()) return null;
        for (GuiElement e : elements) {
            GuiElement out = findElementDeep(e, elementId);
            if (out != null) return out;
        }
        return null;
    }

    private GuiElement findElementDeep(GuiElement e, String targetId) {
        if (e == null) return null;
        if (targetId.equals(e.getId())) return e;

        if (e instanceof GuiList list) {
            for (GuiBlock slot : list.getSlotRootsView()) {
                GuiElement out = findElementDeep(slot, targetId);
                if (out != null) return out;
            }
        }

        if (e instanceof GuiBlock b) {
            for (GuiElement c : b.getChildren()) {
                GuiElement out = findElementDeep(c, targetId);
                if (out != null) return out;
            }
        } else if (e instanceof GuiGhost g) {
            for (GuiElement c : g.getChildren()) {
                GuiElement out = findElementDeep(c, targetId);
                if (out != null) return out;
            }
        }

        return null;
    }

    // =================================================
    // UPDATE
    // =================================================
    public void update(long window) {
        if (!active) return;

        if (movable) {
            handleDrag(window);
        }

        for (GuiElement e : elements) {
            preUpdateDeep(e);
            updateDeep(e, window);
            postUpdateDeep(e);
        }
    }

    private void handleDrag(long window) {

        if (GuiContext.isMouseConsumed()) return;

        int mx = GuiContext.getMouseX();
        int my = GuiContext.getMouseY();
        boolean down = GuiContext.isMouseLeftDown();

        if (!dragging) {
            if (!down) return;

            boolean hasHandle = hasAnyDragHandle();
            boolean canStart = hasHandle
                    ? isMouseOverAnyDragHandle(mx, my)
                    : isMouseOverInteractive(mx, my);

            if (canStart) {
                dragging = true;
                dragStartMouseX = mx;
                dragStartMouseY = my;
                dragStartOffX = screenOffsetX;
                dragStartOffY = screenOffsetY;
                GuiContext.consumeMouse();
            }
            return;
        }

        GuiContext.consumeMouse();

        if (!down) {
            dragging = false;
            return;
        }

        int dx = mx - dragStartMouseX;
        int dy = my - dragStartMouseY;

        screenOffsetX = dragStartOffX + dx;
        screenOffsetY = dragStartOffY + dy;
    }

    private boolean hasAnyDragHandle() {
        for (GuiElement e : elements) {
            if (hasDragHandleDeep(e)) return true;
        }
        return false;
    }

    private boolean hasDragHandleDeep(GuiElement e) {
        if (e == null) return false;
        if (e.isDragHandle()) return true;

        if (e instanceof GuiList list) {
            for (GuiBlock slot : list.getSlotRootsView()) {
                if (hasDragHandleDeep(slot)) return true;
            }
        }

        if (e instanceof GuiBlock b) {
            for (GuiElement c : b.getChildren()) if (hasDragHandleDeep(c)) return true;
        } else if (e instanceof GuiGhost g) {
            for (GuiElement c : g.getChildren()) if (hasDragHandleDeep(c)) return true;
        }

        return false;
    }

    private boolean isMouseOverAnyDragHandle(int mx, int my) {
        for (int i = elements.size() - 1; i >= 0; i--) {
            if (isMouseOverDragHandleDeep(elements.get(i), mx, my)) return true;
        }
        return false;
    }

    private boolean isMouseOverDragHandleDeep(GuiElement e, int mx, int my) {
        if (e == null || !e.isVisible()) return false;

        if (e instanceof GuiList list) {
            List<GuiBlock> slots = list.getSlotRootsView();
            for (int i = slots.size() - 1; i >= 0; i--) {
                if (isMouseOverDragHandleDeep(slots.get(i), mx, my)) return true;
            }
        }

        if (e instanceof GuiBlock b) {
            List<GuiElement> ch = b.getChildren();
            for (int i = ch.size() - 1; i >= 0; i--) {
                if (isMouseOverDragHandleDeep(ch.get(i), mx, my)) return true;
            }
        } else if (e instanceof GuiGhost g) {
            List<GuiElement> ch = g.getChildren();
            for (int i = ch.size() - 1; i >= 0; i--) {
                if (isMouseOverDragHandleDeep(ch.get(i), mx, my)) return true;
            }
        }

        return e.isDragHandle() && e.isMouseOver(mx, my);
    }

    // =================================================
    // LAYOUT PASS (apply screen offset)
    // =================================================
    private void preUpdateDeep(GuiElement e) {
        if (e == null) return;

        e.setScreenOffset(screenOffsetX, screenOffsetY);
        e.preUpdate();

        if (e instanceof GuiList list) {
            for (GuiBlock slot : list.getSlotRootsView()) preUpdateDeep(slot);
        }

        if (e instanceof GuiBlock b) {
            for (GuiElement c : b.getChildren()) preUpdateDeep(c);
        } else if (e instanceof GuiGhost g) {
            for (GuiElement c : g.getChildren()) preUpdateDeep(c);
        }
    }

    private void updateDeep(GuiElement e, long window) {
        if (e == null) return;

        e.update(window);

        if (e instanceof GuiBlock b) {
            for (GuiElement c : b.getChildren()) updateDeep(c, window);
        } else if (e instanceof GuiGhost g) {
            for (GuiElement c : g.getChildren()) updateDeep(c, window);
        }
    }

    private void postUpdateDeep(GuiElement e) {
        if (e == null) return;

        e.postUpdate();

        if (e instanceof GuiList list) {
            for (GuiBlock slot : list.getSlotRootsView()) postUpdateDeep(slot);
        }

        if (e instanceof GuiBlock b) {
            for (GuiElement c : b.getChildren()) postUpdateDeep(c);
        } else if (e instanceof GuiGhost g) {
            for (GuiElement c : g.getChildren()) postUpdateDeep(c);
        }
    }

    // =================================================
    // RENDER
    // =================================================
    public void render() {
        if (!active) return;
        for (GuiElement e : elements) renderDeep(e);
    }

    private void renderDeep(GuiElement e) {
        if (e == null || !e.isVisible()) return;

        e.render();

        if (e instanceof GuiList list) {
            for (GuiBlock slot : list.getSlotRootsView()) renderDeep(slot);
            return;
        }

        if (e instanceof GuiBlock b) {
            for (GuiElement c : b.getChildren()) renderDeep(c);
        } else if (e instanceof GuiGhost g) {
            for (GuiElement c : g.getChildren()) renderDeep(c);
        }
    }

    public void renderNanoVG() {
        if (!active) return;
        for (GuiElement e : elements) renderNanoVGDeep(e);
    }

    private void renderNanoVGDeep(GuiElement e) {
        if (e == null || !e.isVisible()) return;

        e.renderNanoVG();

        if (e instanceof GuiList list) {
            for (GuiBlock slot : list.getSlotRootsView()) renderNanoVGDeep(slot);
            return;
        }

        if (e instanceof GuiBlock b) {
            for (GuiElement c : b.getChildren()) renderNanoVGDeep(c);
        } else if (e instanceof GuiGhost g) {
            for (GuiElement c : g.getChildren()) renderNanoVGDeep(c);
        }
    }

    // =================================================
    // HIT TEST (interactive)
    // =================================================
    public boolean isMouseOverInteractive(double mx, double my) {
        if (!active) return false;
        for (int i = elements.size() - 1; i >= 0; i--) {
            if (isMouseOverInteractiveDeep(elements.get(i), mx, my)) return true;
        }
        return false;
    }

    private boolean isMouseOverInteractiveDeep(GuiElement e, double mx, double my) {
        if (e == null || !e.isVisible()) return false;

        if (e instanceof GuiList list) {
            List<GuiBlock> slots = list.getSlotRootsView();
            for (int i = slots.size() - 1; i >= 0; i--) {
                if (isMouseOverInteractiveDeep(slots.get(i), mx, my)) return true;
            }
            return e.isInteractive() && e.isMouseOver(mx, my);
        }

        if (e instanceof GuiBlock b) {
            List<GuiElement> ch = b.getChildren();
            for (int i = ch.size() - 1; i >= 0; i--) {
                if (isMouseOverInteractiveDeep(ch.get(i), mx, my)) return true;
            }
            return e.isInteractive() && e.isMouseOver(mx, my);
        }

        if (e instanceof GuiGhost g) {
            List<GuiElement> ch = g.getChildren();
            for (int i = ch.size() - 1; i >= 0; i--) {
                if (isMouseOverInteractiveDeep(ch.get(i), mx, my)) return true;
            }
            return e.isInteractive() && e.isMouseOver(mx, my);
        }

        return e.isInteractive() && e.isMouseOver(mx, my);
    }

    // =================================================
    // HIT TEST (visible surface)
    // =================================================
    public boolean isMouseOverVisible(double mx, double my) {
        if (!active) return false;
        for (int i = elements.size() - 1; i >= 0; i--) {
            if (isMouseOverVisibleDeep(elements.get(i), mx, my)) return true;
        }
        return false;
    }

    private boolean isMouseOverVisibleDeep(GuiElement e, double mx, double my) {
        if (e == null || !e.isVisible()) return false;

        if (e instanceof GuiList list) {
            List<GuiBlock> slots = list.getSlotRootsView();
            for (int i = slots.size() - 1; i >= 0; i--) {
                if (isMouseOverVisibleDeep(slots.get(i), mx, my)) return true;
            }
            return e.isMouseOver(mx, my);
        }

        if (e instanceof GuiBlock b) {
            List<GuiElement> ch = b.getChildren();
            for (int i = ch.size() - 1; i >= 0; i--) {
                if (isMouseOverVisibleDeep(ch.get(i), mx, my)) return true;
            }
            return e.isMouseOver(mx, my);
        }

        if (e instanceof GuiGhost g) {
            List<GuiElement> ch = g.getChildren();
            for (int i = ch.size() - 1; i >= 0; i--) {
                if (isMouseOverVisibleDeep(ch.get(i), mx, my)) return true;
            }
            return e.isMouseOver(mx, my);
        }

        return e.isMouseOver(mx, my);
    }

    // =================================================
    // TOOLTIP HIT-TEST
    // =================================================
    public String findTooltipAt(double mx, double my) {
        if (!active) return null;

        for (int i = elements.size() - 1; i >= 0; i--) {
            String tip = findTooltipDeep(elements.get(i), mx, my);
            if (tip != null && !tip.isBlank()) return tip;
        }
        return null;
    }

    private String findTooltipDeep(GuiElement e, double mx, double my) {
        if (e == null || !e.isVisible()) return null;

        if (e instanceof GuiList list) {
            List<GuiBlock> slots = list.getSlotRootsView();
            for (int i = slots.size() - 1; i >= 0; i--) {
                String t = findTooltipDeep(slots.get(i), mx, my);
                if (t != null && !t.isBlank()) return t;
            }
            return tooltipIfHover(e, mx, my);
        }

        if (e instanceof GuiBlock b) {
            List<GuiElement> ch = b.getChildren();
            for (int i = ch.size() - 1; i >= 0; i--) {
                String t = findTooltipDeep(ch.get(i), mx, my);
                if (t != null && !t.isBlank()) return t;
            }
            return tooltipIfHover(e, mx, my);
        }

        if (e instanceof GuiGhost g) {
            List<GuiElement> ch = g.getChildren();
            for (int i = ch.size() - 1; i >= 0; i--) {
                String t = findTooltipDeep(ch.get(i), mx, my);
                if (t != null && !t.isBlank()) return t;
            }
            return tooltipIfHover(e, mx, my);
        }

        return tooltipIfHover(e, mx, my);
    }

    private String tooltipIfHover(GuiElement e, double mx, double my) {
        if (e == null || !e.isVisible()) return null;

        String t = e.getTooltip();
        if (t == null || t.isBlank()) return null;
        if (!e.isMouseOver(mx, my)) return null;

        return t;
    }

    // =================================================
    // FORCE LAYOUT
    // =================================================
    public void forceLayoutResolve() {
        for (GuiElement e : elements) {
            preUpdateDeep(e);
            postUpdateDeep(e);
        }
    }
}