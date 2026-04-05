package fr.example.map.terrain;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;

public final class TerrainMaskBuilder {

    private TerrainMaskBuilder() {}

    public static BufferedImage buildMaskOverlay(
            String terrainBmpPath,
            TerrainColorRegistry registry,
            int targetWidth,
            int targetHeight
    ) {
        BufferedImage src = loadTerrainBmp(terrainBmpPath);
        if (src == null) {
            return new BufferedImage(
                    Math.max(1, targetWidth),
                    Math.max(1, targetHeight),
                    BufferedImage.TYPE_INT_ARGB
            );
        }

        BufferedImage scaled = scaleTo(src, targetWidth, targetHeight);
        BufferedImage out = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_ARGB);

        int unknown = 0;

        for (int y = 0; y < targetHeight; y++) {
            for (int x = 0; x < targetWidth; x++) {
                int argb = scaled.getRGB(x, y);

                int r = (argb >> 16) & 0xFF;
                int g = (argb >> 8) & 0xFF;
                int b = (argb) & 0xFF;

                TerrainColorDef def = registry.getByRgb(r, g, b);

                int outR = 0;
                int outG = 0;
                int outB = 0;
                int outA = 255;

                if (def != null) {
                    String tex = def.getTexture().toLowerCase();

                    if (containsAny(tex, "grass", "plains", "plain", "field", "steppe")) {
                        outR = 255;
                    } else if (containsAny(tex, "rock", "stone", "mountain", "cliff")) {
                        outG = 255;
                    } else if (containsAny(tex, "snow", "ice", "glacier")) {
                        outB = 255;
                    } else if (containsAny(tex, "sand", "desert", "dune")) {
                        // sable : on le range provisoirement côté grass
                        // pour rester compatible avec la V1 du shader.
                        outR = 180;
                    } else if (containsAny(tex, "forest", "woods", "jungle")) {
                        // forêt : base herbe renforcée
                        outR = 220;
                    } else {
                        // fallback : si texture inconnue, on la range vers grass.
                        outR = 255;
                    }
                } else {
                    unknown++;
                    // fallback visuel neutre : herbe faible
                    outR = 180;
                }

                int packed =
                        ((outA & 0xFF) << 24) |
                                ((outR & 0xFF) << 16) |
                                ((outG & 0xFF) << 8) |
                                (outB & 0xFF);

                out.setRGB(x, y, packed);
            }
        }

        System.out.println("[TERRAIN] terrain mask built " + targetWidth + "x" + targetHeight + " | unknown=" + unknown);
        return out;
    }

    private static BufferedImage loadTerrainBmp(String path) {
        try {
            File f = new File(path);
            if (!f.exists()) {
                System.err.println("[TERRAIN] terrain.bmp missing: " + path);
                return null;
            }
            return ImageIO.read(f);
        } catch (Exception e) {
            System.err.println("[TERRAIN] terrain.bmp load failed: " + e.getMessage());
            return null;
        }
    }

    private static BufferedImage scaleTo(BufferedImage src, int w, int h) {
        if (src.getWidth() == w && src.getHeight() == h) return src;

        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return out;
    }

    private static boolean containsAny(String s, String... keys) {
        if (s == null) return false;
        for (String k : keys) {
            if (s.contains(k)) return true;
        }
        return false;
    }
}