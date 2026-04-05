package fr.example.time;

import fr.example.gui.GuiContext;

public final class TimeGuiActionDispatcher {

    private TimeGuiActionDispatcher() {}

    public static void handle(String id, TimeEngine engine) {

        if (engine == null || id == null) return;

        if ("time.pause_toggle".equals(id)) {
            engine.togglePause();
            return;
        }

        if (id.startsWith("time.speed.")) {
            try {
                int speed = Integer.parseInt(
                        id.substring("time.speed.".length())
                );
                engine.setSpeed(speed);
                engine.setPaused(false);
            } catch (NumberFormatException ignored) {}
        }
    }
}

