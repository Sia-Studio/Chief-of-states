package fr.example.relief;

import org.lwjgl.BufferUtils;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

import static org.lwjgl.opengl.GL11.GL_FLOAT;
import static org.lwjgl.opengl.GL11.GL_TRIANGLES;
import static org.lwjgl.opengl.GL11.GL_UNSIGNED_INT;
import static org.lwjgl.opengl.GL11.glDrawElements;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.glEnableVertexAttribArray;
import static org.lwjgl.opengl.GL20.glVertexAttribPointer;
import static org.lwjgl.opengl.GL30.*;

/**
 * Mesh GPU shader-friendly pour le relief.
 *
 * Layout :
 * - location 0 = vec3 position
 * - location 1 = vec2 uv
 * - location 2 = vec3 normal
 */
public final class ReliefGpuMesh {

    private int vaoId;
    private int vboPosId;
    private int vboUvId;
    private int vboNormalId;
    private int eboId;

    private int indexCount;
    private boolean uploaded;

    public ReliefGpuMesh(ReliefTerrainMesh mesh) {
        upload(mesh);
    }

    public void upload(ReliefTerrainMesh mesh) {
        destroy();

        if (mesh == null) return;
        if (mesh.vertices == null || mesh.vertices.length == 0) return;
        if (mesh.uvs == null || mesh.uvs.length == 0) return;
        if (mesh.normals == null || mesh.normals.length == 0) return;
        if (mesh.indices == null || mesh.indices.length == 0) return;

        FloatBuffer posBuf = BufferUtils.createFloatBuffer(mesh.vertices.length);
        posBuf.put(mesh.vertices).flip();

        FloatBuffer uvBuf = BufferUtils.createFloatBuffer(mesh.uvs.length);
        uvBuf.put(mesh.uvs).flip();

        FloatBuffer normalBuf = BufferUtils.createFloatBuffer(mesh.normals.length);
        normalBuf.put(mesh.normals).flip();

        IntBuffer idxBuf = BufferUtils.createIntBuffer(mesh.indices.length);
        idxBuf.put(mesh.indices).flip();

        vaoId = glGenVertexArrays();
        glBindVertexArray(vaoId);

        vboPosId = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vboPosId);
        glBufferData(GL_ARRAY_BUFFER, posBuf, GL_STATIC_DRAW);
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(0, 3, GL_FLOAT, false, 0, 0L);

        vboUvId = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vboUvId);
        glBufferData(GL_ARRAY_BUFFER, uvBuf, GL_STATIC_DRAW);
        glEnableVertexAttribArray(1);
        glVertexAttribPointer(1, 2, GL_FLOAT, false, 0, 0L);

        vboNormalId = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vboNormalId);
        glBufferData(GL_ARRAY_BUFFER, normalBuf, GL_STATIC_DRAW);
        glEnableVertexAttribArray(2);
        glVertexAttribPointer(2, 3, GL_FLOAT, false, 0, 0L);

        eboId = glGenBuffers();
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, eboId);
        glBufferData(GL_ELEMENT_ARRAY_BUFFER, idxBuf, GL_STATIC_DRAW);

        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glBindVertexArray(0);

        indexCount = mesh.indices.length;
        uploaded = true;

        System.out.println(
                "[RELIEF][GPU] uploaded"
                        + " vao=" + vaoId
                        + " posVbo=" + vboPosId
                        + " uvVbo=" + vboUvId
                        + " normalVbo=" + vboNormalId
                        + " ebo=" + eboId
                        + " indices=" + indexCount
        );
    }

    public void bindAndDraw() {
        if (!uploaded || vaoId == 0 || indexCount <= 0) return;

        glBindVertexArray(vaoId);
        glDrawElements(GL_TRIANGLES, indexCount, GL_UNSIGNED_INT, 0L);
        glBindVertexArray(0);
    }

    public void destroy() {
        if (eboId != 0) {
            glDeleteBuffers(eboId);
            eboId = 0;
        }
        if (vboNormalId != 0) {
            glDeleteBuffers(vboNormalId);
            vboNormalId = 0;
        }
        if (vboUvId != 0) {
            glDeleteBuffers(vboUvId);
            vboUvId = 0;
        }
        if (vboPosId != 0) {
            glDeleteBuffers(vboPosId);
            vboPosId = 0;
        }
        if (vaoId != 0) {
            glDeleteVertexArrays(vaoId);
            vaoId = 0;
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