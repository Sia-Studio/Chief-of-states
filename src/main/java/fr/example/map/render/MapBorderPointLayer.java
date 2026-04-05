package fr.example.map.render;

import org.lwjgl.BufferUtils;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;

/**
 * Couche GPU de points 2D pour frontières dynamiques.
 *
 * V2 :
 * - positions XY bufferisées
 * - couleur uniforme au draw
 * - compatible pipeline GL fixe
 */
public final class MapBorderPointLayer {

    private int vbo;
    private int pointCount;
    private boolean uploaded;

    public void upload(List<float[]> points) {
        destroy();

        if (points == null || points.isEmpty()) return;

        FloatBuffer fb = BufferUtils.createFloatBuffer(points.size() * 2);

        int written = 0;
        for (float[] p : points) {
            if (p == null || p.length < 2) continue;
            fb.put(p[0]).put(p[1]);
            written++;
        }

        fb.flip();
        if (written <= 0 || !fb.hasRemaining()) return;

        vbo = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glBufferData(GL_ARRAY_BUFFER, fb, GL_STATIC_DRAW);
        glBindBuffer(GL_ARRAY_BUFFER, 0);

        pointCount = written;
        uploaded = true;

        System.out.println("[BORDERS][GPU] uploaded points=" + pointCount + " vbo=" + vbo);
    }

    public void render(float pointSize, float r, float g, float b, float a) {
        if (!uploaded || vbo == 0 || pointCount <= 0) return;

        glDisable(GL_TEXTURE_2D);

        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        glColor4f(r, g, b, a);
        glPointSize(pointSize);

        glEnableClientState(GL_VERTEX_ARRAY);

        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glVertexPointer(2, GL_FLOAT, 0, 0L);

        glDrawArrays(GL_POINTS, 0, pointCount);

        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glDisableClientState(GL_VERTEX_ARRAY);

        glPointSize(1f);
        glColor4f(1f, 1f, 1f, 1f);

        glDisable(GL_BLEND);
        glEnable(GL_TEXTURE_2D);
    }

    public void destroy() {
        if (vbo != 0) {
            glDeleteBuffers(vbo);
            vbo = 0;
        }
        pointCount = 0;
        uploaded = false;
    }

    public boolean isUploaded() {
        return uploaded;
    }

    public int getPointCount() {
        return pointCount;
    }

    public static List<float[]> deduplicateIntPoints(List<int[]> src) {
        List<float[]> out = new ArrayList<>();
        if (src == null || src.isEmpty()) return out;

        Set<Long> seen = new HashSet<>();

        for (int[] p : src) {
            if (p == null || p.length < 2) continue;

            int x = p[0];
            int y = p[1];

            long key = (((long) x) << 32) ^ (y & 0xffffffffL);
            if (!seen.add(key)) continue;

            out.add(new float[]{x + 0.5f, y + 0.5f});
        }

        return out;
    }
}