// file: src/main/java/fr/example/map/vector/VectorTexturedRibbonLayer.java
package fr.example.map.vector;

import org.lwjgl.BufferUtils;

import java.nio.FloatBuffer;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;

public final class VectorTexturedRibbonLayer {

    private int vbo;
    private int vertexCount;
    private boolean uploaded;

    /**
     * Format interleavé :
     * x, y, u, v
     */
    public void upload(float[] vertices) {
        destroy();

        if (vertices == null || vertices.length < 12) {
            return;
        }
        if ((vertices.length % 4) != 0) {
            throw new IllegalArgumentException("Ribbon vertices length must be multiple of 4");
        }

        FloatBuffer fb = BufferUtils.createFloatBuffer(vertices.length);
        fb.put(vertices);
        fb.flip();

        vbo = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glBufferData(GL_ARRAY_BUFFER, fb, GL_STATIC_DRAW);
        glBindBuffer(GL_ARRAY_BUFFER, 0);

        vertexCount = vertices.length / 4;
        uploaded = true;

        System.out.println("[VECTOR][RIBBON] upload vbo=" + vbo + " vertices=" + vertexCount);
    }

    public void render(int textureId, float alpha) {
        if (!uploaded || vbo == 0 || vertexCount <= 0 || textureId == 0 || alpha <= 0f) return;

        glEnable(GL_TEXTURE_2D);
        glBindTexture(GL_TEXTURE_2D, textureId);

        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        glColor4f(1f, 1f, 1f, alpha);

        glEnableClientState(GL_VERTEX_ARRAY);
        glEnableClientState(GL_TEXTURE_COORD_ARRAY);

        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glVertexPointer(2, GL_FLOAT, 4 * Float.BYTES, 0L);
        glTexCoordPointer(2, GL_FLOAT, 4 * Float.BYTES, 2L * Float.BYTES);

        glDrawArrays(GL_TRIANGLES, 0, vertexCount);

        glBindBuffer(GL_ARRAY_BUFFER, 0);

        glDisableClientState(GL_TEXTURE_COORD_ARRAY);
        glDisableClientState(GL_VERTEX_ARRAY);

        glColor4f(1f, 1f, 1f, 1f);
        glDisable(GL_BLEND);
    }

    public void destroy() {
        if (vbo != 0) {
            glDeleteBuffers(vbo);
            vbo = 0;
        }
        vertexCount = 0;
        uploaded = false;
    }

    public boolean isUploaded() {
        return uploaded;
    }

    public int getVertexCount() {
        return vertexCount;
    }
}