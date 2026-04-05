package fr.example.gui.render;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE;

public final class TextureManager {

    private static final Map<String, Integer> CACHE = new HashMap<>();
    private static final String ROOT = "resources_ldn";

    private TextureManager() {}

    // =========================
    // API UTILITAIRE
    // =========================
    public static boolean exists(String path) {
        if (path == null || path.isBlank()) return false;
        File file = new File(ROOT, path);
        return file.exists() && file.isFile();
    }

    // =========================
    // GET / LOAD
    // =========================
    public static int get(String path) {

        if (path == null || path.isBlank()) return 0;

        // =========================
        // 🔒 SANITIZE PATH (CRUCIAL)
        // =========================
        int pngIndex = path.indexOf(".png");
        if (pngIndex != -1) {
            path = path.substring(0, pngIndex + 4);
        }

        Integer cached = CACHE.get(path);
        if (cached != null) return cached;

        try {
            BufferedImage img = loadImageArgb(path); // ✅ force ARGB
            int texId = upload(img);
            CACHE.put(path, texId);
            return texId;

        } catch (Exception e) {
            System.err.println("❌ Erreur chargement texture : " + path);
            e.printStackTrace();
            return 0;
        }
    }

    public static void bind(String path) {
        if (path == null || path.isBlank()) return;
        int tex = get(path);
        if (tex != 0) {
            glBindTexture(GL_TEXTURE_2D, tex);
        }
    }

    // =========================
    // IMAGE LOAD (ARGB garanti)
    // =========================
    private static BufferedImage loadImageArgb(String path) throws Exception {

        File file = new File(ROOT, path);
        if (!file.exists()) {
            throw new IllegalStateException(
                    "Texture introuvable : " + file.getAbsolutePath()
            );
        }

        BufferedImage src = ImageIO.read(file);
        if (src == null) {
            throw new IllegalStateException(
                    "ImageIO.read a retourné null : " + file
            );
        }

        // ✅ conversion ARGB (garantit alpha correct + getRGB stable)
        if (src.getType() != BufferedImage.TYPE_INT_ARGB) {
            BufferedImage argb = new BufferedImage(
                    src.getWidth(),
                    src.getHeight(),
                    BufferedImage.TYPE_INT_ARGB
            );
            Graphics2D g = argb.createGraphics();
            g.drawImage(src, 0, 0, null);
            g.dispose();
            return argb;
        }

        return src;
    }

    // =========================
    // UPLOAD OPENGL (RGBA8)
    // =========================
    private static int upload(BufferedImage img) {

        int tex = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, tex);

        int w = img.getWidth();
        int h = img.getHeight();

        int[] pixels = new int[w * h];
        img.getRGB(0, 0, w, h, pixels, 0, w);

        // ✅ évite problèmes d’alignement (textures non multiples de 4)
        glPixelStorei(GL_UNPACK_ALIGNMENT, 1);

        ByteBuffer buffer = ByteBuffer.allocateDirect(w * h * 4);

        // (ton mapping UV actuel est OK; pas besoin de flip ici)
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = pixels[y * w + x];
                buffer.put((byte) ((argb >> 16) & 0xFF)); // R
                buffer.put((byte) ((argb >> 8) & 0xFF));  // G
                buffer.put((byte) (argb & 0xFF));         // B
                buffer.put((byte) ((argb >> 24) & 0xFF)); // A
            }
        }
        buffer.flip();

        // ✅ internalFormat RGBA8 (plus propre que GL_RGBA)
        glTexImage2D(
                GL_TEXTURE_2D,
                0,
                GL_RGBA8,
                w,
                h,
                0,
                GL_RGBA,
                GL_UNSIGNED_BYTE,
                buffer
        );

        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);

        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);

        return tex;
    }
}
