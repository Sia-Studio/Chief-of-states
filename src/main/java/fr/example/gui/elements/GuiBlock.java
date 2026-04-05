// file: src/main/java/fr/example/gui/elements/GuiBlock.java
package fr.example.gui.elements;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class GuiBlock extends GuiElement {

    private final List<GuiElement> children = new ArrayList<>();

    public GuiBlock(String id) {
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
        return false;
    }

    @Override
    public void update(long window) {
        if (!visible) return;

        // ✅ IMPORTANT:
        // On propage le layout offset du block (SANS movable),
        // sinon le screenOffset est appliqué 2 fois aux enfants.
        final int ox = this.getLayoutFinalX();
        final int oy = this.getLayoutFinalY();

        for (GuiElement c : children) {
            if (c == null || !c.isVisible()) continue;

            c.setParentOffset(ox, oy);

            c.preUpdate();
            c.update(window);
            c.postUpdate();
        }
    }

    @Override
    public void render() {}
    @Override
    public void renderNanoVG() {}
}