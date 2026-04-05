package fr.example.relief.terrain;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

public final class TerrainMap {

    private BufferedImage image;

    public boolean load(String bmpPath) {
        try {
            File f = new File(bmpPath);
            if (!f.exists()) {
                System.err.println("[TERRAIN] bmp missing: " + bmpPath);
                image = null;
                return false;
            }

            image = ImageIO.read(f);
            if (image == null) {
                System.err.println("[TERRAIN] bmp unreadable: " + bmpPath);
                return false;
            }

            System.out.println("[TERRAIN] bmp loaded " + image.getWidth() + "x" + image.getHeight());
            return true;
        } catch (Exception e) {
            image = null;
            System.err.println("[TERRAIN] bmp load failed: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    public boolean isLoaded() {
        return image != null;
    }

    public int getWidth() {
        return image != null ? image.getWidth() : 0;
    }

    public int getHeight() {
        return image != null ? image.getHeight() : 0;
    }

    public int getRgbKeyAt(int x, int y) {
        if (image == null) return 0;
        if (x < 0 || y < 0 || x >= image.getWidth() || y >= image.getHeight()) return 0;
        return image.getRGB(x, y) & 0xFFFFFF;
    }

    public BufferedImage getImage() {
        return image;
    }

    /**
     * Resize explicite pixel-center -> nearest source.
     *
     * IMPORTANT :
     * on n'utilise plus Graphics2D.drawImage(...)
     * pour éviter tout recalage implicite différent
     * de la vérité raster du moteur carte.
     */
    public BufferedImage scaledTo(int targetW, int targetH) {
        int w = Math.max(1, targetW);
        int h = Math.max(1, targetH);

        if (image == null) {
            return new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        }

        int srcW = image.getWidth();
        int srcH = image.getHeight();

        if (srcW == w && srcH == h) {
            return image;
        }

        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);

        for (int y = 0; y < h; y++) {
            float v = (y + 0.5f) / (float) h;
            int sy = sampleSourceIndex(v, srcH);

            for (int x = 0; x < w; x++) {
                float u = (x + 0.5f) / (float) w;
                int sx = sampleSourceIndex(u, srcW);

                out.setRGB(x, y, image.getRGB(sx, sy));
            }
        }

        return out;
    }

    /**
     * Construit une image indexée pour le shader atlas.
     *
     * Encodage :
     * - R = atlasIndex (0..255)
     * - G/B = atlasIndex (debug)
     * - A = 255 si terrain trouvé, 0 sinon
     *
     * IMPORTANT :
     * mapping explicite pixel-center target -> nearest source
     * pour parler exactement du même pixel logique que la carte.
     */
    public BufferedImage buildAtlasIndexImage(
            int targetW,
            int targetH,
            TerrainRegistry registry
    ) {
        int w = Math.max(1, targetW);
        int h = Math.max(1, targetH);

        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);

        if (image == null || registry == null || registry.isEmpty()) {
            return out;
        }

        int srcW = image.getWidth();
        int srcH = image.getHeight();

        int unknown = 0;

        for (int y = 0; y < h; y++) {
            float v = (y + 0.5f) / (float) h;
            int sy = sampleSourceIndex(v, srcH);

            for (int x = 0; x < w; x++) {
                float u = (x + 0.5f) / (float) w;
                int sx = sampleSourceIndex(u, srcW);

                int rgbKey = image.getRGB(sx, sy) & 0xFFFFFF;
                TerrainType type = registry.getByKey(rgbKey);

                int atlasIndex = (type != null) ? type.getAtlasIndex() : -1;
                if (atlasIndex < 0) {
                    unknown++;
                    out.setRGB(x, y, 0x00000000);
                    continue;
                }

                int c = atlasIndex & 0xFF;
                int argb = (0xFF << 24) | (c << 16) | (c << 8) | c;
                out.setRGB(x, y, argb);
            }
        }

        System.out.println(
                "[TERRAIN] atlas index image built "
                        + w + "x" + h
                        + " from src=" + srcW + "x" + srcH
                        + " | unknown=" + unknown
        );

        return out;
    }

    /**
     * u/v normalisés de centre de pixel cible -> index source nearest.
     */
    private int sampleSourceIndex(float normalizedCenter, int srcSize) {
        if (srcSize <= 1) return 0;

        float src = normalizedCenter * srcSize - 0.5f;
        int idx = Math.round(src);
        if (idx < 0) idx = 0;
        if (idx >= srcSize) idx = srcSize - 1;
        return idx;
    }
}