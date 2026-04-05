// file: src/main/java/fr/example/gui/elements/GuiGhost.java
package fr.example.gui.elements;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * GuiGhost — conteneur "invisible" (layout only).
 *
 * Règles COS WM :
 * - Même logique que GuiBlock : enfants RELATIFS au ghost
 * - Peut être hit-testable/drag_handle selon flags (hérite de GuiElement)
 *
 * ✅ FIX MOVABLE (double offset) :
 * - on propage aux enfants le layoutFinalX/layoutFinalY (SANS screenOffset),
 *   sinon le movable est appliqué 2 fois (GuiScreen + conteneur).
 */
public final class GuiGhost extends GuiElement {

    private final List<GuiElement> children = new ArrayList<>();

    public GuiGhost(String id) {
        super(id);
    }

    public void add(GuiElement e) {
        if (e == null) return;
        children.add(e);
    }

    public List<GuiElement> getChildren() {
        return Collections.unmodifiableList(children);
    }

    @Override
    public boolean isInteractive() {
        // un ghost n'est pas interactif, MAIS peut servir de drag_handle (flag)
        return false;
    }

    @Override
    public void update(long window) {
        if (!visible) return;

        // ✅ IMPORTANT: offset layout-only (sinon double movable)
        final int ox = this.getLayoutFinalX();
        final int oy = this.getLayoutFinalY();

        for (GuiElement c : children) {
            if (c == null || !c.isVisible()) continue;

            // ✅ enfants relatifs au ghost (sans screenOffset)
            c.setParentOffset(ox, oy);

            c.preUpdate();
            c.update(window);
            c.postUpdate();
        }
    }

    @Override
    public void render() {
        // invisible
    }

    @Override
    public void renderNanoVG() {
        // invisible
    }
}