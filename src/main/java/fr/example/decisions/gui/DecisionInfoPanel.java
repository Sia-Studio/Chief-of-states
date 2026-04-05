package fr.example.decisions.gui;

import fr.example.decisions.DecisionDef;
import fr.example.ui.NanoVGRenderer;

public final class DecisionInfoPanel {

    private DecisionInfoPanel() {}

    public static void render(
            DecisionDef d,
            float x,
            float y
    ) {
        if (d == null) return;

        NanoVGRenderer.drawPanel(
                x + 20,
                y + 20,
                360,
                220,
                0.85f
        );

        NanoVGRenderer.drawText(
                x + 30, y + 45,
                d.id,
                18
        );

        NanoVGRenderer.drawText(
                x + 30, y + 80,
                "Coût : " + (d.cost != null ? d.cost : "aucun"),
                14
        );

        NanoVGRenderer.drawText(
                x + 30, y + 110,
                "Conditions : ...",
                14
        );

        NanoVGRenderer.drawText(
                x + 30, y + 150,
                "Effets : " + d.effects.size(),
                14
        );
    }
}
