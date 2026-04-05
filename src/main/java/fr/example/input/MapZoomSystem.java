package fr.example.input;

import fr.example.map.MapPanel;

/**
 * Système NEPPA – zoom carte
 */
public final class MapZoomSystem {

    private final MapPanel panel;

    public MapZoomSystem(MapPanel panel) {
        this.panel = panel;
    }

    public void onScroll(double offset) {
        if (offset == 0) return;

        panel.zoom(offset);
    }
}
