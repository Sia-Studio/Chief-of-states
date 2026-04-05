package fr.example.map.mappanelgroup;

import org.lwjgl.BufferUtils;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.nio.ByteBuffer;

import static org.lwjgl.opengl.GL11.*;

public final class MapPanelTextureSupport {

    private ByteBuffer scratch = BufferUtils.createByteBuffer(1024 * 1024);

    public void ensureScratch(int bytes) {
        if (scratch == null || scratch.capacity() < bytes) {
            scratch = BufferUtils.createByteBuffer(Math.max(bytes, 1024 * 1024));
        }
        scratch.clear();
        scratch.limit(bytes);
    }

    public int uploadTexture(BufferedImage img) {
        return uploadTextureInternal(img, GL_CLAMP, GL_NEAREST, GL_NEAREST);
    }

    public int uploadTextureRepeatLinear(BufferedImage img) {
        return uploadTextureInternal(img, GL_REPEAT, GL_LINEAR, GL_LINEAR);
    }

    private int uploadTextureInternal(
            BufferedImage img,
            int wrapMode,
            int minFilter,
            int magFilter
    ) {
        int tex = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, tex);

        int w = img.getWidth();
        int h = img.getHeight();

        int[] src = img.getRaster().getDataBuffer() instanceof DataBufferInt
                ? ((DataBufferInt) img.getRaster().getDataBuffer()).getData()
                : null;

        int bytes = w * h * 4;
        ensureScratch(bytes);

        if (src != null) {
            for (int argb : src) {
                scratch.put((byte) ((argb >> 16) & 0xFF));
                scratch.put((byte) ((argb >> 8) & 0xFF));
                scratch.put((byte) (argb & 0xFF));
                scratch.put((byte) ((argb >> 24) & 0xFF));
            }
        } else {
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int argb = img.getRGB(x, y);
                    scratch.put((byte) ((argb >> 16) & 0xFF));
                    scratch.put((byte) ((argb >> 8) & 0xFF));
                    scratch.put((byte) (argb & 0xFF));
                    scratch.put((byte) ((argb >> 24) & 0xFF));
                }
            }
        }

        scratch.flip();

        glTexImage2D(
                GL_TEXTURE_2D, 0, GL_RGBA,
                w, h,
                0, GL_RGBA, GL_UNSIGNED_BYTE, scratch
        );

        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, minFilter);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, magFilter);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, wrapMode);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, wrapMode);

        return tex;
    }

    public void updateTextureFullFast(int tex, BufferedImage img) {
        glBindTexture(GL_TEXTURE_2D, tex);

        int w = img.getWidth();
        int h = img.getHeight();

        int[] src = img.getRaster().getDataBuffer() instanceof DataBufferInt
                ? ((DataBufferInt) img.getRaster().getDataBuffer()).getData()
                : null;

        int bytes = w * h * 4;
        ensureScratch(bytes);

        if (src != null) {
            for (int argb : src) {
                scratch.put((byte) ((argb >> 16) & 0xFF));
                scratch.put((byte) ((argb >> 8) & 0xFF));
                scratch.put((byte) (argb & 0xFF));
                scratch.put((byte) ((argb >> 24) & 0xFF));
            }
        } else {
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int argb = img.getRGB(x, y);
                    scratch.put((byte) ((argb >> 16) & 0xFF));
                    scratch.put((byte) ((argb >> 8) & 0xFF));
                    scratch.put((byte) (argb & 0xFF));
                    scratch.put((byte) ((argb >> 24) & 0xFF));
                }
            }
        }

        scratch.flip();

        glTexSubImage2D(
                GL_TEXTURE_2D, 0,
                0, 0,
                w, h,
                GL_RGBA, GL_UNSIGNED_BYTE,
                scratch
        );
    }

    public void updateTextureRectFast(int tex, BufferedImage img, int rx, int ry, int rw, int rh) {
        glBindTexture(GL_TEXTURE_2D, tex);

        int w = img.getWidth();
        int h = img.getHeight();

        if (rw <= 0 || rh <= 0) return;
        if (rx < 0 || ry < 0 || rx + rw > w || ry + rh > h) return;

        int[] src = img.getRaster().getDataBuffer() instanceof DataBufferInt
                ? ((DataBufferInt) img.getRaster().getDataBuffer()).getData()
                : null;

        int bytes = rw * rh * 4;
        ensureScratch(bytes);

        if (src != null) {
            for (int y = 0; y < rh; y++) {
                int base = (ry + y) * w + rx;
                for (int x = 0; x < rw; x++) {
                    int argb = src[base + x];
                    scratch.put((byte) ((argb >> 16) & 0xFF));
                    scratch.put((byte) ((argb >> 8) & 0xFF));
                    scratch.put((byte) (argb & 0xFF));
                    scratch.put((byte) ((argb >> 24) & 0xFF));
                }
            }
        } else {
            for (int y = 0; y < rh; y++) {
                for (int x = 0; x < rw; x++) {
                    int argb = img.getRGB(rx + x, ry + y);
                    scratch.put((byte) ((argb >> 16) & 0xFF));
                    scratch.put((byte) ((argb >> 8) & 0xFF));
                    scratch.put((byte) (argb & 0xFF));
                    scratch.put((byte) ((argb >> 24) & 0xFF));
                }
            }
        }

        scratch.flip();

        glTexSubImage2D(
                GL_TEXTURE_2D, 0,
                rx, ry,
                rw, rh,
                GL_RGBA, GL_UNSIGNED_BYTE,
                scratch
        );
    }

    public void drawQuad(float w, float h) {
        glBegin(GL_QUADS);
        glTexCoord2f(0, 0); glVertex2f(0, 0);
        glTexCoord2f(1, 0); glVertex2f(w, 0);
        glTexCoord2f(1, 1); glVertex2f(w, h);
        glTexCoord2f(0, 1); glVertex2f(0, h);
        glEnd();
    }
}