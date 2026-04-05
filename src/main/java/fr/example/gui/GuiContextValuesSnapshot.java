// file: src/main/java/fr/example/gui/GuiContextValuesSnapshot.java
package fr.example.gui;

import java.util.Map;

final class GuiContextValuesSnapshot {

    private GuiContextValuesSnapshot() {}

    static boolean isEmpty() {
        return GuiContext.debugSnapshot().isEmpty();
    }

    static Map<String, String> snapshot() {
        return GuiContext.debugSnapshot();
    }
}