package fr.example.map.vector;

import fr.example.map.State;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Renderer des fills vectoriels des états.
 *
 * Principe :
 * - rebuild uniquement quand la topologie change
 * - couleur choisie au render selon l'owner courant
 * - permet d'aligner les couleurs avec les contours vectoriels arrondis
 */
public final class MapVectorFillRenderer {

    private static final int DEFAULT_COLOR = 0xFF777777;

    private final VectorTriangulator triangulator = new VectorTriangulator();

    private final Map<String, List<VectorFillLayer>> stateLayers = new LinkedHashMap<>();
    private VectorShapeRegistry registry;

    public void rebuild(VectorShapeRegistry registry) {
        destroy();

        this.registry = registry;
        if (registry == null || registry.getAllStateShapes().isEmpty()) {
            return;
        }

        long t0 = System.nanoTime();

        for (Map.Entry<String, List<VectorShape>> e : registry.getAllStateShapes().entrySet()) {
            String stateId = e.getKey();
            List<VectorShape> shapes = e.getValue();
            if (stateId == null || stateId.isBlank() || shapes == null || shapes.isEmpty()) continue;

            List<VectorFillLayer> layers = new ArrayList<>();

            for (VectorShape shape : shapes) {
                if (shape == null || !shape.isValid()) continue;

                float[] tris = triangulator.triangulate(shape);
                if (tris == null || tris.length < 6) continue;

                VectorFillLayer layer = new VectorFillLayer();
                layer.upload(tris);

                if (layer.isUploaded()) {
                    layers.add(layer);
                }
            }

            if (!layers.isEmpty()) {
                stateLayers.put(stateId, layers);
            }
        }

        long t1 = System.nanoTime();

        int shapeCount = 0;
        int vertexCount = 0;
        for (List<VectorFillLayer> list : stateLayers.values()) {
            shapeCount += list.size();
            for (VectorFillLayer l : list) {
                vertexCount += l.getVertexCount();
            }
        }

        System.out.println(
                "[VECTOR][FILLS] rebuild ms=" + ((t1 - t0) / 1_000_000.0)
                        + " | states=" + stateLayers.size()
                        + " | layers=" + shapeCount
                        + " | vertices=" + vertexCount
        );
    }

    public void renderStates(
            Map<String, State> states,
            Map<String, Integer> ownerColors
    ) {
        renderStates(states, ownerColors, 1.0f);
    }

    public void renderStates(
            Map<String, State> states,
            Map<String, Integer> ownerColors,
            float alphaMultiplier
    ) {
        if (stateLayers.isEmpty()) return;

        float alphaMul = clamp01(alphaMultiplier);

        for (Map.Entry<String, List<VectorFillLayer>> e : stateLayers.entrySet()) {
            String stateId = e.getKey();
            List<VectorFillLayer> layers = e.getValue();
            if (layers == null || layers.isEmpty()) continue;

            State state = (states != null) ? states.get(stateId) : null;

            int argb = resolveColor(state, ownerColors);
            float a = (((argb >> 24) & 0xFF) / 255f) * alphaMul;
            float r = ((argb >> 16) & 0xFF) / 255f;
            float g = ((argb >> 8)  & 0xFF) / 255f;
            float b = ( argb        & 0xFF) / 255f;

            if (a <= 0f) continue;

            for (VectorFillLayer layer : layers) {
                layer.render(r, g, b, a);
            }
        }
    }

    private int resolveColor(State state, Map<String, Integer> ownerColors) {
        if (state == null) return DEFAULT_COLOR;

        String owner = state.getOwner();
        int rgb = (ownerColors != null)
                ? ownerColors.getOrDefault(owner, DEFAULT_COLOR)
                : DEFAULT_COLOR;

        return rgb | 0xFF000000;
    }

    public void destroy() {
        for (List<VectorFillLayer> list : stateLayers.values()) {
            if (list == null) continue;
            for (VectorFillLayer layer : list) {
                if (layer != null) layer.destroy();
            }
        }
        stateLayers.clear();
        registry = null;
    }

    private float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}