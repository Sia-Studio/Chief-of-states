// file: src/main/java/fr/example/map/vector/MapVectorBorderRenderer.java
package fr.example.map.vector;

import fr.example.relief.ReliefConfig;

/**
 * Renderer vectoriel optimisé.
 *
 * Plus de glBegin/glEnd à chaque frame :
 * - build une fois les buffers GPU
 * - rendu rapide via GL_LINES
 *
 * Hiérarchie visuelle :
 * - cantons : fins / gris
 * - états   : multipass noir via 3 couches VBO
 */
public final class MapVectorBorderRenderer {

    private static final float CANTON_ZOOM_THRESHOLD = 1.60f;

    private static final float STATE_OUTER_OFFSET = 0.45f;
    private static final float STATE_MID_OFFSET   = 0.20f;

    private final VectorLineLayer cantonLayer = new VectorLineLayer();
    private final VectorLineLayer stateOuterLayer = new VectorLineLayer();
    private final VectorLineLayer stateMidLayer = new VectorLineLayer();
    private final VectorLineLayer stateCoreLayer = new VectorLineLayer();

    private final VectorBorderMeshBuilder meshBuilder = new VectorBorderMeshBuilder();

    private VectorShapeRegistry registry;

    public void rebuild(VectorShapeRegistry registry) {
        this.registry = registry;

        if (registry == null) {
            cantonLayer.destroy();
            stateOuterLayer.destroy();
            stateMidLayer.destroy();
            stateCoreLayer.destroy();
            return;
        }

        long t0 = System.nanoTime();

        float[] cantonVerts = meshBuilder.buildCantonLines(registry);
        float[] stateOuterVerts = meshBuilder.buildStateLinesExpanded(registry, STATE_OUTER_OFFSET);
        float[] stateMidVerts = meshBuilder.buildStateLinesExpanded(registry, STATE_MID_OFFSET);
        float[] stateCoreVerts = meshBuilder.buildStateLinesCore(registry);

        cantonLayer.upload(cantonVerts);
        stateOuterLayer.upload(stateOuterVerts);
        stateMidLayer.upload(stateMidVerts);
        stateCoreLayer.upload(stateCoreVerts);

        long t1 = System.nanoTime();

        System.out.println(
                "[VECTOR][BORDERS][VBO] rebuild ms=" + ((t1 - t0) / 1_000_000.0)
                        + " | cantonVertices=" + cantonLayer.getVertexCount()
                        + " | stateOuterVertices=" + stateOuterLayer.getVertexCount()
                        + " | stateMidVertices=" + stateMidLayer.getVertexCount()
                        + " | stateCoreVertices=" + stateCoreLayer.getVertexCount()
        );
    }

    public void renderAll(float zoom) {
        if (registry == null) return;

        if (zoom >= CANTON_ZOOM_THRESHOLD) {
            renderCantonBorders();
        }

        renderStateBorders();
    }

    public void renderCantonBorders() {
        cantonLayer.render(0.22f, 0.22f, 0.22f, ReliefConfig.CANTON_BORDER_ALPHA);
    }

    public void renderStateBorders() {
        stateOuterLayer.render(0f, 0f, 0f, 0.1f);
        stateMidLayer.render(0f, 0f, 0f, 0.1f);
        stateCoreLayer.render(0f, 0f, 0f, 0.1f);
    }

    public void dispose() {
        cantonLayer.destroy();
        stateOuterLayer.destroy();
        stateMidLayer.destroy();
        stateCoreLayer.destroy();
        registry = null;
    }
}