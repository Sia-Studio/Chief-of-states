// file: src/main/java/fr/example/gui/army/ArmyGuiActionDispatcher.java
package fr.example.gui.army;

import fr.example.gui.GuiManager;

public final class ArmyGuiActionDispatcher {

    private ArmyGuiActionDispatcher() {}

    public static void handle(String action, String arg) {
        if (action == null || action.isBlank()) return;
        String a = action.trim();

        // open
        if ("army.open".equals(a) || "open.army".equals(a)) {
            GuiManager.open("army");
            ArmyGuiController.onOpen();
            return;
        }

        // select by index: "army.select.<i>"
        if (a.startsWith("army.select.")) {
            String idxStr = a.substring("army.select.".length()).trim();
            try {
                int idx = Integer.parseInt(idxStr);
                ArmyGuiController.selectIndex(idx);
            } catch (Exception ignored) {}
            return;
        }

        // close
        if ("close.gui".equals(a) || "close.army".equals(a)) {
            GuiManager.close();
        }
    }
}