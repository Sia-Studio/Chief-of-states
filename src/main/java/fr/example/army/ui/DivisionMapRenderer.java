package fr.example.army.ui;

import fr.example.army.Division;
import fr.example.ui.TextRenderer;

import java.util.List;
import java.util.Map;

public class DivisionMapRenderer {

    private final List<Division> divisions;
    private final Map<Integer, float[]> cantonCenters;

    public DivisionMapRenderer(
            List<Division> divisions,
            Map<Integer, float[]> cantonCenters
    ) {
        this.divisions = divisions;
        this.cantonCenters = cantonCenters;
    }

    public void render() {

        if (divisions == null || cantonCenters == null) return;

        for (Division d : divisions) {

            float[] pos = cantonCenters.get(d.getCurrentCanton());
            if (pos == null) continue;

            float x = pos[0];
            float y = pos[1];

            // DEBUG / MVP
            TextRenderer.drawText("DIV", x - 10, y - 10);
            TextRenderer.drawText(d.getId(), x - 10, y + 5);
        }
    }
}
