// file: src/main/java/fr/example/map/models/RailModelRenderer.java
package fr.example.map.models;

import fr.example.map.heightmap.HeightmapService;
import fr.example.map.mappanelgroup.MapCamera;
import fr.example.map.mappanelgroup.MapViewport;
import fr.example.relief.ReliefConfig;
import fr.example.relief.shader.Mat4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.lwjgl.opengl.GL11.*;

public final class RailModelRenderer {

    private final List<RailInstance> instances = new ArrayList<>();

    private final String objPath;
    private final int mapWidth;
    private final int mapHeight;

    // Longueur réelle du modèle Blender (IMPORTANT)
    private static final float MODEL_LENGTH = 23f;

    public RailModelRenderer(String objPath, int mapWidth, int mapHeight) {
        this.objPath = objPath;
        this.mapWidth = mapWidth;
        this.mapHeight = mapHeight;
    }

    // =========================================================
    // BUILD INSTANCES (CORRIGÉ)
    // =========================================================

    public void rebuildInstances(
            List<List<Integer>> paths,
            Map<Integer, int[]> cantonCenters
    ) {
        instances.clear();

        if (paths == null || cantonCenters == null) return;

        for (List<Integer> path : paths) {
            if (path == null || path.size() < 2) continue;

            for (int i = 0; i < path.size() - 1; i++) {

                int a = path.get(i);
                int b = path.get(i + 1);

                int[] ca = cantonCenters.get(a);
                int[] cb = cantonCenters.get(b);

                if (ca == null || cb == null) continue;

                float startX = ca[0];
                float startY = ca[1];

                float endX = cb[0];
                float endY = cb[1];

                // 🔥 HEIGHTMAP ALIGNÉE (CRITIQUE)
                float startZ = HeightmapService.sampleRegisteredNormalizedHeightAt(
                        ca[0], ca[1],
                        mapWidth, mapHeight
                ) * ReliefConfig.HEIGHT_SCALE * ReliefConfig.RELIEF_EXAGGERATION;

                float endZ = HeightmapService.sampleRegisteredNormalizedHeightAt(
                        cb[0], cb[1],
                        mapWidth, mapHeight
                ) * ReliefConfig.HEIGHT_SCALE * ReliefConfig.RELIEF_EXAGGERATION;

                RailInstance inst = RailInstance.create(
                        startX, startY, startZ,
                        endX, endY, endZ,
                        MODEL_LENGTH
                );

                instances.add(inst);
            }
        }

        System.out.println("[RAIL] instances rebuilt: " + instances.size());
    }

    // =========================================================
    // HEIGHTMAP UPDATE
    // =========================================================

    public void onHeightmapChanged() {
        // Rien ici car on reconstruit via MapPanel
        System.out.println("[RAIL] heightmap changed");
    }

    // =========================================================
    // RENDER (CORRIGÉ)
    // =========================================================

    public void render(MapCamera camera, MapViewport viewport) {
        if (instances.isEmpty()) return;

        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        glEnable(GL_DEPTH_TEST);

        float[] projection = buildProjection(viewport);
        float[] view = buildView(camera);

        for (RailInstance inst : instances) {

            float[] model = Mat4f.identity();

            // Translation
            model = Mat4f.mul(model,
                    Mat4f.translate(
                            inst.getCenterX(),
                            inst.getCenterY(),
                            inst.getCenterZ()
                    )
            );

            // Orientation horizontale
            model = Mat4f.mul(model,
                    Mat4f.rotateZ((float) Math.toRadians(inst.getYawDeg()))
            );

            // 🔥 Inclinaison relief (IMPORTANT)
            model = Mat4f.mul(model,
                    Mat4f.rotateY((float) Math.toRadians(inst.getPitchDeg()))
            );

            // Scale
            model = Mat4f.mul(model,
                    Mat4f.scale(
                            inst.getScaleX(),
                            inst.getScaleY(),
                            inst.getScaleZ()
                    )
            );

            float[] mvp = Mat4f.mul(projection, Mat4f.mul(view, model));

            glPushMatrix();
            glMultMatrixf(mvp);

            drawRailSegment();

            glPopMatrix();
        }

        glDisable(GL_DEPTH_TEST);
        glDisable(GL_BLEND);
    }

    // =========================================================
    // DRAW (placeholder simple)
    // =========================================================

    private void drawRailSegment() {
        // TODO remplacer par OBJ réel
        glBegin(GL_LINES);
        glVertex3f(-0.5f, 0f, 0f);
        glVertex3f(0.5f, 0f, 0f);
        glEnd();
    }

    // =========================================================
    // MATRICES
    // =========================================================

    private float[] buildProjection(MapViewport viewport) {
        float aspect = viewport.getScreenWidth() / (float) viewport.getScreenHeight();
        return Mat4f.perspective(60f, aspect, 0.1f, 10000f);
    }

    private float[] buildView(MapCamera camera) {
        float[] view = Mat4f.identity();

        view = Mat4f.mul(view,
                Mat4f.translate(
                        -camera.getCamX(),
                        -camera.getCamY(),
                        -300f
                )
        );

        return view;
    }

    // =========================================================
    // DISPOSE
    // =========================================================

    public void dispose() {
        instances.clear();
    }
}