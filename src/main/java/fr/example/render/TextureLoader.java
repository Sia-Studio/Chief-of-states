package fr.example.render;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;

public class TextureLoader {

    public static int load(String path) {
        try (InputStream is = TextureLoader.class
                .getClassLoader()
                .getResourceAsStream(path)) {

            if (is == null) {
                System.err.println("❌ Texture introuvable : " + path);
                return -1;
            }

            BufferedImage img = ImageIO.read(is);
            int tex = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);

            ByteBuffer buffer = imageToBuffer(img);

            GL11.glTexImage2D(
                    GL11.GL_TEXTURE_2D,
                    0,
                    GL11.GL_RGBA,
                    img.getWidth(),
                    img.getHeight(),
                    0,
                    GL11.GL_RGBA,
                    GL11.GL_UNSIGNED_BYTE,
                    buffer
            );

            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);

            return tex;

        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        }
    }

    private static ByteBuffer imageToBuffer(BufferedImage img) {
        int[] pixels = img.getRGB(0, 0, img.getWidth(), img.getHeight(), null, 0, img.getWidth());
        ByteBuffer buffer = BufferUtils.createByteBuffer(img.getWidth() * img.getHeight() * 4);

        for (int y = img.getHeight() - 1; y >= 0; y--) {
            for (int x = 0; x < img.getWidth(); x++) {
                int p = pixels[y * img.getWidth() + x];
                buffer.put((byte)((p >> 16) & 0xFF));
                buffer.put((byte)((p >> 8) & 0xFF));
                buffer.put((byte)(p & 0xFF));
                buffer.put((byte)((p >> 24) & 0xFF));
            }
        }
        buffer.flip();
        return buffer;
    }
}
