package fr.example.relief;

import org.lwjgl.BufferUtils;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;

/**
 * Buffers GPU du terrain relief.
 *
 * V1 bufferisée compatible OpenGL fixe :
 * - VBO positions
 * - VBO UV
 * - EBO indices
 *
 * Pas encore de shader obligatoire.
 * Pas encore de normals utilisées au draw.
 */
public final class ReliefTerrainBuffers {

    private int vboPositions;
    private int vboUvs;
    private int eboIndices;

    private int indexCount;
    private boolean uploaded;

    public void upload(ReliefTerrainMesh mesh) {
        destroy();

        if (mesh == null) return;
        if (mesh.vertices == null || mesh.vertices.length == 0) return;
        if (mesh.uvs == null || mesh.uvs.length == 0) return;
        if (mesh.indices == null || mesh.indices.length == 0) return;

        FloatBuffer posBuf = BufferUtils.createFloatBuffer(mesh.vertices.length);
        posBuf.put(mesh.vertices).flip();

        FloatBuffer uvBuf = BufferUtils.createFloatBuffer(mesh.uvs.length);
        uvBuf.put(mesh.uvs).flip();

        IntBuffer idxBuf = BufferUtils.createIntBuffer(mesh.indices.length);
        idxBuf.put(mesh.indices).flip();

        vboPositions = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vboPositions);
        glBufferData(GL_ARRAY_BUFFER, posBuf, GL_STATIC_DRAW);

        vboUvs = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vboUvs);
        glBufferData(GL_ARRAY_BUFFER, uvBuf, GL_STATIC_DRAW);

        eboIndices = glGenBuffers();
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, eboIndices);
        glBufferData(GL_ELEMENT_ARRAY_BUFFER, idxBuf, GL_STATIC_DRAW);

        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, 0);

        indexCount = mesh.indices.length;
        uploaded = true;

        System.out.println(
                "[RELIEF][GPU] uploaded"
                        + " posVbo=" + vboPositions
                        + " uvVbo=" + vboUvs
                        + " ebo=" + eboIndices
                        + " indices=" + indexCount
        );
    }

    public void bindAndDraw() {
        if (!uploaded || indexCount <= 0) return;

        glEnableClientState(GL_VERTEX_ARRAY);
        glEnableClientState(GL_TEXTURE_COORD_ARRAY);

        glBindBuffer(GL_ARRAY_BUFFER, vboPositions);
        glVertexPointer(3, GL_FLOAT, 0, 0L);

        glBindBuffer(GL_ARRAY_BUFFER, vboUvs);
        glTexCoordPointer(2, GL_FLOAT, 0, 0L);

        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, eboIndices);
        glDrawElements(GL_TRIANGLES, indexCount, GL_UNSIGNED_INT, 0L);

        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, 0);
        glBindBuffer(GL_ARRAY_BUFFER, 0);

        glDisableClientState(GL_TEXTURE_COORD_ARRAY);
        glDisableClientState(GL_VERTEX_ARRAY);
    }

    public void destroy() {
        if (vboPositions != 0) {
            glDeleteBuffers(vboPositions);
            vboPositions = 0;
        }
        if (vboUvs != 0) {
            glDeleteBuffers(vboUvs);
            vboUvs = 0;
        }
        if (eboIndices != 0) {
            glDeleteBuffers(eboIndices);
            eboIndices = 0;
        }

        indexCount = 0;
        uploaded = false;
    }

    public boolean isUploaded() {
        return uploaded;
    }

    public int getIndexCount() {
        return indexCount;
    }
}