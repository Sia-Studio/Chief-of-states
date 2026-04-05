package fr.example.map.render;

import fr.example.map.State;
import fr.example.map.StateMapRenderer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Renderer dynamique des frontières carte.
 *
 * V3 :
 * - couche états
 * - couche cantons
 * - cantons affichés seulement à partir d'un certain zoom
 */
public final class MapBorderPointRenderer {

    private static final float CANTON_ZOOM_THRESHOLD = 1.60f;

    private final MapBorderPointLayer stateBordersLayer = new MapBorderPointLayer();
    private final MapBorderPointLayer cantonBordersLayer = new MapBorderPointLayer();

    public void rebuild(
            Map<String, State> states,
            StateMapRenderer renderer
    ) {
        rebuildStateBorders(states);
        rebuildCantonBorders(states, renderer);
    }

    public void rebuildStateBorders(Map<String, State> states) {
        List<int[]> raw = new ArrayList<>();

        if (states != null && !states.isEmpty()) {
            for (State s : states.values()) {
                if (s == null) continue;
                if (s.isOcean()) continue;

                List<int[]> border = s.getBorderPixels();
                if (border == null || border.isEmpty()) continue;

                raw.addAll(border);
            }
        }

        stateBordersLayer.upload(MapBorderPointLayer.deduplicateIntPoints(raw));

        System.out.println("[BORDERS][STATE] rebuilt points=" + stateBordersLayer.getPointCount());
    }

    public void rebuildCantonBorders(
            Map<String, State> states,
            StateMapRenderer renderer
    ) {
        List<int[]> raw = new ArrayList<>();

        if (states != null && renderer != null) {
            for (State s : states.values()) {
                if (s == null) continue;

                for (Integer canton : s.getCantons()) {
                    if (canton == null) continue;

                    List<int[]> border = renderer.getCantonBorderPixels(canton);
                    if (border == null || border.isEmpty()) continue;

                    raw.addAll(border);
                }
            }
        }

        cantonBordersLayer.upload(MapBorderPointLayer.deduplicateIntPoints(raw));

        System.out.println("[BORDERS][CANTON] rebuilt points=" + cantonBordersLayer.getPointCount());
    }

    public void renderStateBorders() {
        // états : noir net
        stateBordersLayer.render(1.20f, 0f, 0f, 0f, 0.95f);
    }

    public void renderCantonBorders() {
        // cantons : plus légers visuellement
        cantonBordersLayer.render(1.00f, 0.15f, 0.15f, 0.15f, 0.45f);
    }

    public void renderAll(float zoom) {
        if (zoom >= CANTON_ZOOM_THRESHOLD) {
            renderCantonBorders();
        }
        renderStateBorders();
    }

    public void dispose() {
        stateBordersLayer.destroy();
        cantonBordersLayer.destroy();
    }
}