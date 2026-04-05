package fr.example.map.mappanelgroup;

import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;

import static org.lwjgl.opengl.GL11.*;

public final class TextureUploadHelper {

    private TextureUploadHelper() {}

    public static int upload(BufferedImage img) {

        int tex = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, tex);

        ByteBuffer buffer = ByteBuffer.allocateDirect(
                img.getWidth() * img.getHeight() * 4
        );

        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int argb = img.getRGB(x, y);
                buffer.put((byte) ((argb >> 16) & 0xFF));
                buffer.put((byte) ((argb >> 8) & 0xFF));
                buffer.put((byte) (argb & 0xFF));
                buffer.put((byte) ((argb >> 24) & 0xFF));
            }
        }
        buffer.flip();

        glTexImage2D(
                GL_TEXTURE_2D,
                0,
                GL_RGBA,
                img.getWidth(),
                img.getHeight(),
                0,
                GL_RGBA,
                GL_UNSIGNED_BYTE,
                buffer
        );

        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);

        return tex;
    }
}
