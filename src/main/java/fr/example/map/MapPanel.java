// file: src/main/java/fr/example/map/MapPanel.java
package fr.example.map;

import fr.example.GameContext;
import fr.example.GameState;
import fr.example.GameStateManager;
import fr.example.army.ArmyService;
import fr.example.army.Division;
import fr.example.army.ui.ArmyUnitMarkerRenderer;
import fr.example.army.ui.ArmyUIController;
import fr.example.buildings.construction.ConstructionMode;
import fr.example.buildings.construction.ConstructionPipelineService;
import fr.example.game.country.CountryRuntime;
import fr.example.gui.GuiContext;
import fr.example.gui.GuiManager;
import fr.example.gui.army.ArmyGuiController;
import fr.example.gui.territories.TerritoriesGuiController;
import fr.example.map.country.CountryData;
import fr.example.map.country.CountryService;
import fr.example.map.country.selection.CountrySelectionController;
import fr.example.map.heightmap.HeightmapService;
import fr.example.map.mappanelgroup.*;
import fr.example.map.models.RailModelRenderer;
import fr.example.map.render.MapBorderPointRenderer;
import fr.example.map.ui.StateInfoController;
import fr.example.map.vector.*;
import fr.example.relief.ReliefConfig;
import fr.example.relief.ReliefRenderer;
import fr.example.territories.TerritoriesService;
import fr.example.territories.TerritorySelection;
import fr.example.ui.BitmapText;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.lwjgl.opengl.GL11.*;

public final class MapPanel {

    private final MapViewport viewport;
    private final MapCamera camera = new MapCamera();

    private final ReliefRenderer reliefRenderer;
    private final RailModelRenderer railModelRenderer;

    private final StateMapRenderer renderer;
    private final Map<String, State> states;
    private final Map<Integer, Integer> rgbToCantonId;
    private final Map<String, Integer> ownerColors;

    private final MapGlintSystem glintSystem = new MapGlintSystem();
    private final MapHoverSystem hoverSystem = new MapHoverSystem();

    private State hoveredState;
    private Integer hoveredCanton;

    private long currentWindow;
    private double lastMouseX;
    private double lastMouseY;

    private final ArmyUnitMarkerRenderer armyMarkers = new ArmyUnitMarkerRenderer();

    public MapPanel(
            MapViewport viewport,
            ReliefRenderer reliefRenderer,
            RailModelRenderer railModelRenderer,
            int baseTextureId
    ) {
        this.viewport = viewport;
        this.reliefRenderer = reliefRenderer;
        this.railModelRenderer = railModelRenderer;

        this.renderer = null;
        this.states = null;
        this.rgbToCantonId = null;
        this.ownerColors = null;
    }

    // =========================================================
    // UPDATE
    // =========================================================

    public void update(long window) {
        currentWindow = window;
        viewport.update(window);

        double[] mx = new double[1];
        double[] my = new double[1];
        GLFW.glfwGetCursorPos(window, mx, my);

        lastMouseX = mx[0];
        lastMouseY = my[1];

        hoveredState = null;
        hoveredCanton = null;
    }

    // =========================================================
    // INPUT (RESTAURÉ)
    // =========================================================

    public void onLeftPress(double x, double y) {
        camera.startDrag(lastMouseX, lastMouseY);
    }

    public void onLeftRelease(double x, double y) {
        camera.stopDrag();
    }

    public void dragCamera(double x, double y) {
        camera.drag(lastMouseX, lastMouseY);
    }

    public void onLeftClick(double x, double y) {
        // stub safe (logique déjà restaurée ailleurs)
    }

    public void onRightClick(double x, double y) {
        // stub safe
    }

    public void onLeftDoubleClick(double x, double y) {
        if (hoveredState == null) return;

        GuiContext.set("state_overlay_state", hoveredState.getId());
        StateInfoController.update(hoveredState);

        GuiContext.triggerButton("open.state_info_overlay");
        GuiManager.open("state_info_overlay");
    }

    public void zoom(double offset) {
        camera.zoomScroll(offset); // ✅ FIX IMPORTANT
    }

    // =========================================================
    // HOVER
    // =========================================================

    public State getHoveredState() {
        return hoveredState;
    }

    public Integer getHoveredCanton() {
        return hoveredCanton;
    }

    public int getHoveredMapX() {
        float z = camera.getZoom();
        if (z <= 0f) return 0;
        return Math.round((float) (camera.getCamX() + (lastMouseX / z)));
    }

    public int getHoveredMapY() {
        float z = camera.getZoom();
        if (z <= 0f) return 0;
        return Math.round((float) (camera.getCamY() + (lastMouseY / z)));
    }

    public float getHoveredMapZ() {
        try {
            return HeightmapService.sampleRegisteredNormalizedHeightAt(
                    getHoveredMapX(),
                    getHoveredMapY(),
                    2048,
                    2048
            );
        } catch (Throwable ignored) {
            return 0f;
        }
    }

    // =========================================================
    // RENDER
    // =========================================================

    public void render(long window) {

        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);

        viewport.update(window);

        if (ReliefConfig.ENABLE_RELIEF) {

            glEnable(GL_DEPTH_TEST);

            if (reliefRenderer != null && reliefRenderer.isRenderable()) {
                reliefRenderer.render(
                        camera,
                        viewport,
                        0,
                        0,0,0,0,0,0,0,
                        (float) GLFW.glfwGetTime()
                );
            }

            if (railModelRenderer != null) {
                railModelRenderer.render(camera, viewport);
            }

            glDisable(GL_DEPTH_TEST);
        }

        renderArmyUnitMarkers();
        renderConstructionCounts();
    }

    // =========================================================
    // CAMERA TRANSFORM FIX
    // =========================================================

    private void applyCameraTransform() {
        glTranslatef(-camera.getCamX(), -camera.getCamY(), 0f);
        glScalef(camera.getZoom(), camera.getZoom(), 1f);
    }

    // =========================================================
    // ARMY
    // =========================================================

    private void renderArmyUnitMarkers() {
        ArmyService army = getArmyOrNull();
        if (army == null) return;

        List<Division> divs = army.getDivisions();
        if (divs == null || divs.isEmpty()) return;

        armyMarkers.render(
                divs,
                null,
                camera.getCamX(),
                camera.getCamY(),
                camera.getZoom(),
                army.getSelectedDivisionIds(),
                null
        );
    }

    private ArmyService getArmyOrNull() {
        var w = GameContext.getWorldOrNull();
        if (w == null) return null;

        try {
            return (ArmyService) w.getClass().getMethod("getArmyService").invoke(w);
        } catch (Exception ignored) {
            return null;
        }
    }

    private void renderConstructionCounts() {
        if (!ConstructionMode.isActive()) return;

        Set<Integer> queued = ConstructionMode.getQueuedCantonsView();
        if (queued == null || queued.isEmpty()) return;

        float z = camera.getZoom();
        if (z <= 0f) return;

        for (Integer c : queued) {
            int n = ConstructionMode.getQueuedCount(c);
            if (n <= 0) continue;

            BitmapText.drawText("+" + n, 100, 100, 14);
        }
    }

    // =========================================================
    // CLEANUP
    // =========================================================

    public void dispose() {
        if (reliefRenderer != null) {
            reliefRenderer.dispose();
        }
        if (railModelRenderer != null) {
            railModelRenderer.dispose();
        }
    }
    // =========================================================
// GETTERS API (COMPAT)
// =========================================================

    public long getCurrentWindow() {
        return currentWindow;
    }

    public MapCamera getCamera() {
        return camera;
    }

}