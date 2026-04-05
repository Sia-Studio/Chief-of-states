package fr.example.time;

import fr.example.gui.GuiContext;

public final class TimeGuiController {

    private TimeGuiController() {}

    public static void update(TimeEngine engine) {

        if (engine == null) return;

        GameTime t = engine.getGameTime();

        // =========================
        // DATE
        // =========================
        GuiContext.set("time_year",
                String.format("%04d", t.getDate().getYear()));

        GuiContext.set("time_month",
                String.format("%02d", t.getDate().getMonthValue()));

        GuiContext.set("time_day",
                String.format("%02d", t.getDate().getDayOfMonth()));

        // =========================
        // HEURE
        // =========================
        GuiContext.set("time_hour",
                String.format("%02d", t.getHour()));

        GuiContext.set("time_minute",
                String.format("%02d", t.getMinute()));

        // =========================
        // PAUSE / PLAY
        // =========================
        GuiContext.set(
                "time_pause_icon",
                engine.isPaused()
                        ? "textures/gui/time_pause.png"
                        : "textures/gui/time_play.png"
        );

        // =========================
        // SPEED BAR (cumulatif)
        // =========================
        int speed = engine.getSpeed();
        for (int i = 1; i <= 10; i++) {
            GuiContext.set(
                    "time_speed_" + i,
                    i <= speed
                            ? "textures/gui/time_" + i + ".png"
                            : "textures/gui/time_not_active.png"
            );
        }
    }
}
