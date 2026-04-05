// file: src/main/java/fr/example/events/gui/EventGuiActionDispatcher.java
package fr.example.events.gui;

public final class EventGuiActionDispatcher {

    private EventGuiActionDispatcher() {}

    /**
     * Actions supportées :
     * - "event.option_0" / "event.option_1" ...
     * - "close.popup" / "close_popup"
     * - "minimize.popup" / "minimize_popup"
     */
    public static void handle(String action) {
        if (action == null || action.isBlank()) return;

        String a = action.trim();

        if ("close.popup".equals(a) || "close_popup".equals(a)) {
            EventGuiController.close();
            return;
        }

        if ("minimize.popup".equals(a) || "minimize_popup".equals(a)) {
            EventGuiController.minimize();
            return;
        }

        if (a.startsWith("event.option_")) {
            String idx = a.substring("event.option_".length()).trim();
            EventGuiController.pickOption(idx);
        }
    }
}
