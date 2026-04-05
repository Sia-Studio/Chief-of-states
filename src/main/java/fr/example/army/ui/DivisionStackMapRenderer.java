package fr.example.army.ui;

import fr.example.army.Division;
import fr.example.ui.TextRenderer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DivisionStackMapRenderer {

    private final List<Division> divisions;
    private final Map<Integer, float[]> cantonCenters;

    public DivisionStackMapRenderer(
            List<Division> divisions,
            Map<Integer, float[]> cantonCenters
    ) {
        this.divisions = divisions;
        this.cantonCenters = cantonCenters;
    }

    public void render() {

        if (divisions == null || cantonCenters == null) return;

        Map<Integer, Integer> stackCount = new HashMap<>();

        for (Division d : divisions) {
            stackCount.merge(
                    d.getCurrentCanton(),
                    1,
                    Integer::sum
            );
        }

        for (Map.Entry<Integer, Integer> entry : stackCount.entrySet()) {

            int count = entry.getValue();
            if (count <= 1) continue;

            float[] pos = cantonCenters.get(entry.getKey());
            if (pos == null) continue;

            TextRenderer.drawText(
                    "DIV x" + count,
                    pos[0] - 18,
                    pos[1] - 8
            );
        }
    }
}
