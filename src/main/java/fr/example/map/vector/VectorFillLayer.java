// file: src/main/java/fr/example/map/vector/VectorFillLayer.java
package fr.example.map.vector;

import org.lwjgl.BufferUtils;

import java.nio.FloatBuffer;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;

/**
 * Couche GPU simple pour triangles 2D.
 *
 * Format :
 * - vertices = x0,y0,x1,y1,x2,y2...
 * - rendu via GL_TRIANGLES
 */
public final class VectorFillLayer {

    private int vbo;
    private int vertexCount;
    private boolean uploaded;

    public void upload(float[] vertices) {
        destroy();

        if (vertices == null || vertices.length < 6) {
            return;
        }

        FloatBuffer fb = BufferUtils.createFloatBuffer(vertices.length);
        fb.put(vertices);
        fb.flip();

        vbo = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glBufferData(GL_ARRAY_BUFFER, fb, GL_STATIC_DRAW);
        glBindBuffer(GL_ARRAY_BUFFER, 0);

        vertexCount = vertices.length / 2;
        uploaded = true;

        System.out.println("[VECTOR][FILL] upload vbo=" + vbo + " vertices=" + vertexCount);
    }

    public void render(float r, float g, float b, float a) {
        if (!uploaded || vbo == 0 || vertexCount <= 0) return;

        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        glColor4f(r, g, b, a);

        glEnableClientState(GL_VERTEX_ARRAY);

        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glVertexPointer(2, GL_FLOAT, 0, 0L);

        glDrawArrays(GL_TRIANGLES, 0, vertexCount);

        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glDisableClientState(GL_VERTEX_ARRAY);

        glColor4f(1f, 1f, 1f, 1f);
        glDisable(GL_BLEND);
        glEnable(GL_TEXTURE_2D);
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