package fr.example.time;

import fr.example.ui.NanoVGRenderer;

public class DatePanel {

    private volatile String text = "2055-01-01";

    // =========================
    // UPDATE
    // =========================

    /**
     * Appelé depuis le thread principal (render)
     */
    public void update(GameTime gameTime) {
        if (gameTime == null) return;
        this.text = gameTime.getDateString();
    }

    // =========================
    // RENDER
    // =========================

    public void render(int w, int h) {

        NanoVGRenderer.drawPanel(
                w - 260, h - 90,
                240, 50,
                0.6f
        );

        NanoVGRenderer.drawText(
                w - 240, h - 70,
                text,
                18
        );
    }
}
