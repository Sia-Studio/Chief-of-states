// file: src/main/java/fr/example/relief/ReliefRenderer.java
package fr.example.relief;

import fr.example.map.mappanelgroup.MapCamera;
import fr.example.map.mappanelgroup.MapViewport;
import fr.example.relief.shader.Mat4f;
import org.lwjgl.opengl.GL11;

public final class ReliefRenderer {

    private ReliefTerrainMesh mesh;

    public ReliefRenderer(ReliefTerrainMesh mesh) {
        this.mesh = mesh;
    }

    public void setMesh(ReliefTerrainMesh mesh) {
        this.mesh = mesh;
    }

    public boolean isRenderable() {
        return mesh != null && mesh.getVertexCount() > 0;
    }

    public void render(
            MapCamera camera,
            MapViewport viewport,
            int baseTexture,
            int grassTex,
            int rockTex,
            int snowTex,
            int terrainMaskTex,
            int waterTex,
            int waterMaskTex,
            int riverTex,
            float time
    ) {
        if (!isRenderable()) return;

        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_BLEND);

        float aspect = viewport.getScreenWidth() / (float) viewport.getScreenHeight();

        // =========================
        // PROJECTION
        // =========================
        float[] projection = Mat4f.perspective(
                60f,
                aspect,
                0.1f,
                10000f
        );

        // =========================
        // VIEW (🔥 FIX)
        // =========================
        float[] view =
                Mat4f.mul(
                        Mat4f.translate(
                                -camera.getCamX(),
                                -camera.getCamY(),
                                -camera.getDistance()
                        ),
                        Mat4f.mul(
                                Mat4f.rotateX((float) Math.toRadians(camera.getRotationY())),
                                Mat4f.rotateZ((float) Math.toRadians(camera.getRotationZ()))
                        )
                );

        float[] model = Mat4f.identity();

        float[] mvp = Mat4f.mul(projection, Mat4f.mul(view, model));

        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glLoadMatrixf(mvp);

        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glLoadIdentity();

        drawMesh();
    }

    private void drawMesh() {
        float[] v = mesh.getVertices();
        int[] idx = mesh.getIndices();

        GL11.glBegin(GL11.GL_TRIANGLES);

        for (int i = 0; i < idx.length; i++) {
            int vi = idx[i] * 3;

            GL11.glVertex3f(
                    v[vi],
                    v[vi + 1],
                    v[vi + 2]
            );
        }

        GL11.glEnd();
    }

    public void dispose() {}
}