// file: src/main/java/fr/example/map/vector/MapVectorOverlayRenderer.java
package fr.example.map.vector;

import fr.example.map.State;
import fr.example.map.mappanelgroup.MapGlintSystem;
import org.lwjgl.opengl.GL11;

import java.util.List;
import java.util.Set;

import static org.lwjgl.opengl.GL11.*;

public final class MapVectorOverlayRenderer {

    private VectorShapeRegistry registry;

    public void rebuild(VectorShapeRegistry registry) {
        this.registry = registry;
    }

    public void dispose() {
        this.registry = null;
    }

    // =================================================
    // SELECTED TERRITORIES
    // =================================================
    public void renderSelectedCantons(Set<Integer> cantonIds, float zoom) {
        if (registry == null || cantonIds == null || cantonIds.isEmpty()) return;

        beginOverlayState();

        float outerOffset = screenPxToWorld(1.40f, zoom);
        float midOffset   = screenPxToWorld(0.70f, zoom);

        for (Integer cantonId : cantonIds) {
            if (cantonId == null || cantonId <= 0) continue;

            VectorShape shape = registry.getCantonShape(cantonId);
            if (shape == null || !shape.isValid()) continue;

            // halo externe cyan
            renderShapeOutlineExpanded(shape, outerOffset, 0.27f, 0.68f, 1.00f, 0.28f, 1.0f);

            // halo médian
            renderShapeOutlineExpanded(shape, midOffset, 0.27f, 0.68f, 1.00f, 0.45f, 1.0f);

            // contour principal
            renderShapeOutline(shape, 0.40f, 0.80f, 1.00f, 0.92f, 1.35f);
        }

        endOverlayState();
    }

    // =================================================
    // GLINT
    // =================================================
    public void renderGlint(MapGlintSystem glintSystem, float zoom) {
        if (registry == null || glintSystem == null || !glintSystem.hasGlint()) return;

        State state = glintSystem.getState();
        Integer canton = glintSystem.getCanton();
        float pulseAlpha = glintSystem.tickAndGetAlpha();

        beginOverlayState();

        // =========================
        // GLINT ÉTAT — BLANC / SOFT
        // =========================
        if (state != null && state.getId() != null && !state.getId().isBlank()) {
            List<VectorShape> stateShapes = registry.getStateShapes(state.getId());
            if (stateShapes != null && !stateShapes.isEmpty()) {
                float o1 = screenPxToWorld(2.00f, zoom);
                float o2 = screenPxToWorld(1.10f, zoom);

                for (VectorShape shape : stateShapes) {
                    if (shape == null || !shape.isValid()) continue;

                    renderShapeOutlineExpanded(shape, o1, 1f, 1f, 1f, pulseAlpha * 0.22f, 1.0f);
                    renderShapeOutlineExpanded(shape, o2, 1f, 1f, 1f, pulseAlpha * 0.34f, 1.0f);
                    renderShapeOutline(shape, 1f, 1f, 1f, pulseAlpha * 0.65f, 1.15f);
                }
            }
        }

        // =========================
        // GLINT CANTON — JAUNE / OR
        // =========================
        if (canton != null && canton > 0) {
            VectorShape shape = registry.getCantonShape(canton);
            if (shape != null && shape.isValid()) {
                float o1 = screenPxToWorld(1.60f, zoom);
                float o2 = screenPxToWorld(0.80f, zoom);

                renderShapeOutlineExpanded(shape, o1, 1.00f, 0.84f, 0.22f, 0.30f, 1.0f);
                renderShapeOutlineExpanded(shape, o2, 1.00f, 0.86f, 0.30f, 0.52f, 1.0f);
                renderShapeOutline(shape, 1.00f, 0.90f, 0.34f, 0.96f, 1.40f);
            }
        }

        endOverlayState();
    }

    // =================================================
    // LOW-LEVEL RENDER
    // =================================================
    private void beginOverlayState() {
        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glDisable(GL_DEPTH_TEST);
    }

    private void endOverlayState() {
        glColor4f(1f, 1f, 1f, 1f);
        glDisable(GL_BLEND);
        glEnable(GL_TEXTURE_2D);
    }

    private void renderShapeOutlineExpanded(
            VectorShape shape,
            float offset,
            float r, float g, float b, float a,
            float lineWidth
    ) {
        if (shape == null || !shape.isValid() || offset <= 0f || a <= 0f) return;

        renderShapeOutlineWithOffset(shape, -offset,  0f,     r, g, b, a, lineWidth);
        renderShapeOutlineWithOffset(shape,  offset,  0f,     r, g, b, a, lineWidth);
        renderShapeOutlineWithOffset(shape,  0f,     -offset, r, g, b, a, lineWidth);
        renderShapeOutlineWithOffset(shape,  0f,      offset, r, g, b, a, lineWidth);

        renderShapeOutlineWithOffset(shape, -offset, -offset, r, g, b, a * 0.85f, lineWidth);
        renderShapeOutlineWithOffset(shape, -offset,  offset, r, g, b, a * 0.85f, lineWidth);
        renderShapeOutlineWithOffset(shape,  offset, -offset, r, g, b, a * 0.85f, lineWidth);
        renderShapeOutlineWithOffset(shape,  offset,  offset, r, g, b, a * 0.85f, lineWidth);
    }

    private void renderShapeOutline(
            VectorShape shape,
            float r, float g, float b, float a,
            float lineWidth
    ) {
        renderShapeOutlineWithOffset(shape, 0f, 0f, r, g, b, a, lineWidth);
    }

    private void renderShapeOutlineWithOffset(
            VectorShape shape,
            float ox, float oy,
            float r, float g, float b, float a,
            float lineWidth
    ) {
        if (shape == null || !shape.isValid()) return;

        GL11.glLineWidth(Math.max(1f, lineWidth));
        glColor4f(r, g, b, a);

        drawPolylineLoop(shape.getOuter(), ox, oy);

        for (VectorPolyline hole : shape.getHoles()) {
            drawPolylineLoop(hole, ox, oy);
        }
    }

    private void drawPolylineLoop(VectorPolyline polyline, float ox, float oy) {
        if (polyline == null || polyline.size() < 2) return;

        List<int[]> pts = polyline.getPoints();
        if (pts == null || pts.size() < 2) return;

        glBegin(polyline.isClosed() ? GL_LINE_LOOP : GL_LINE_STRIP);
        for (int[] p : pts) {
            if (p == null || p.length < 2) continue;
            glVertex2f(p[0] + ox, p[1] + oy);
        }
        glEnd();
    }

    private float screenPxToWorld(float px, float zoom) {
        float z = Math.max(0.0001f, zoom);
        return px / z;
    }
}