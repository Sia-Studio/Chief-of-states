package fr.example.gui.parser;

import fr.example.gui.elements.GuiElement;

import java.util.ArrayList;
import java.util.List;

public final class GuiListTemplate {

    private final List<GuiElement> children = new ArrayList<>();

    public void add(GuiElement e) {
        if (e != null) children.add(e);
    }

    public List<GuiElement> getChildren() {
        return children;
    }
}
