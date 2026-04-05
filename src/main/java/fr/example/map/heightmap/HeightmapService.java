// file: src/main/java/fr/example/map/heightmap/HeightmapService.java
package fr.example.map.heightmap;

import fr.example.relief.ReliefConfig;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

public final class HeightmapService {

    private static final String HEIGHTMAP_PATH =
            "resources_ldn/map/heightmap.bmp";

    private static volatile BufferedImage heightmap;

    private HeightmapService() {}

    public static void ensureLoaded() {
        if (heightmap != null) return;

        synchronized (HeightmapService.class) {
            if (heightmap != null) return;

            try {
                File f = new File(HEIGHTMAP_PATH);
                if (!f.exists()) {
                    System.err.println("[HEIGHTMAP] Missing file: " + HEIGHTMAP_PATH);
                    return;
                }

                heightmap = ImageIO.read(f);
                if (heightmap == null) {
                    System.err.println("[HEIGHTMAP] Failed to read image: " + HEIGHTMAP_PATH);
                    return;
                }

                System.out.println("[HEIGHTMAP] Loaded "
                        + heightmap.getWidth() + "x"
                        + heightmap.getHeight());

            } catch (Exception e) {
                System.err.println("[HEIGHTMAP] Load failed: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    public static void reload() {
        synchronized (HeightmapService.class) {
            heightmap = null;
            ensureLoaded();
        }
    }

    public static BufferedImage getImage() {
        ensureLoaded();
        return heightmap;
    }

    public static int getWidth() {
        return heightmap != null ? heightmap.getWidth() : 0;
    }

    public static int getHeight() {
        return heightmap != null ? heightmap.getHeight() : 0;
    }

    public static int getHeightAt(int x, int y) {
        if (heightmap == null) return 0;
        if (x < 0 || y < 0
                || x >= heightmap.getWidth()
                || y >= heightmap.getHeight()) {
            return 0;
        }

        int argb = heightmap.getRGB(x, y);
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;

        return (r + g + b) / 3;
    }

    public static float getNormalizedHeightAt(int x, int y) {
        return getHeightAt(x, y) / 255f;
    }

    /**
     * Version par défaut : resize doux.
     */
    public static BufferedImage getScaledTo(int targetW, int targetH) {
        return getScaledTo(targetW, targetH, false);
    }

    /**
     * @param preserveSharpness true = nearest-neighbor pour garder
     *                          des transitions plus nettes dans le hillshade
     */
    public static BufferedImage getScaledTo(
            int targetW,
            int targetH,
            boolean preserveSharpness
    ) {
        ensureLoaded();
        if (heightmap == null) return null;

        // applique le recalage source -> carte
        return buildRegisteredScaledImage(
                heightmap,
                targetW,
                targetH,
                preserveSharpness
        );
    }

    private static BufferedImage buildRegisteredScaledImage(
            BufferedImage src,
            int targetW,
            int targetH,
            boolean preserveSharpness
    ) {
        BufferedImage out = new BufferedImage(
                targetW,
                targetH,
                BufferedImage.TYPE_INT_ARGB
        );

        float scaleX = Math.max(0.0001f, ReliefConfig.HEIGHTMAP_SCALE_X);
        float scaleY = Math.max(0.0001f, ReliefConfig.HEIGHTMAP_SCALE_Y);
        float offsetX = ReliefConfig.HEIGHTMAP_OFFSET_X;
        float offsetY = ReliefConfig.HEIGHTMAP_OFFSET_Y;

        for (int y = 0; y < targetH; y++) {
            for (int x = 0; x < targetW; x++) {

                // Coordonnée cible normalisée dans l'espace carte
                float nx = (targetW <= 1) ? 0f : (x / (float) (targetW - 1));
                float ny = (targetH <= 1) ? 0f : (y / (float) (targetH - 1));

                // Reprojection vers l'espace source heightmap
                float sx = nx * (src.getWidth() - 1);
                float sy = ny * (src.getHeight() - 1);

                // Recalage : scale autour du centre + offset
                sx = applyScaleAroundCenter(
                        sx,
                        src.getWidth() - 1,
                        scaleX
                );
                sy = applyScaleAroundCenter(
                        sy,
                        src.getHeight() - 1,
                        scaleY
                );

                sx -= offsetX;
                sy -= offsetY;

                int argb;
                if (preserveSharpness) {
                    int ix = clampInt(Math.round(sx), 0, src.getWidth() - 1);
                    int iy = clampInt(Math.round(sy), 0, src.getHeight() - 1);
                    argb = src.getRGB(ix, iy);
                } else {
                    argb = sampleArgbBilinear(src, sx, sy);
                }

                out.setRGB(x, y, argb);
            }
        }

        System.out.println(
                "[HEIGHTMAP][REGISTER] scaled="
                        + targetW + "x" + targetH
                        + " | offset=(" + offsetX + "," + offsetY + ")"
                        + " | scale=(" + scaleX + "," + scaleY + ")"
        );

        return out;
    }

    private static float applyScaleAroundCenter(float value, float max, float scale) {
        float center = max * 0.5f;
        return center + (value - center) / scale;
    }

    private static int sampleArgbBilinear(BufferedImage img, float x, float y) {
        int w = img.getWidth();
        int h = img.getHeight();

        float cx = clamp(x, 0f, w - 1f);
        float cy = clamp(y, 0f, h - 1f);

        int x0 = (int) Math.floor(cx);
        int y0 = (int) Math.floor(cy);
        int x1 = Math.min(w - 1, x0 + 1);
        int y1 = Math.min(h - 1, y0 + 1);

        float tx = cx - x0;
        float ty = cy - y0;

        int c00 = img.getRGB(x0, y0);
        int c10 = img.getRGB(x1, y0);
        int c01 = img.getRGB(x0, y1);
        int c11 = img.getRGB(x1, y1);

        int a = bilerpChannel((c00 >>> 24) & 0xFF, (c10 >>> 24) & 0xFF, (c01 >>> 24) & 0xFF, (c11 >>> 24) & 0xFF, tx, ty);
        int r = bilerpChannel((c00 >>> 16) & 0xFF, (c10 >>> 16) & 0xFF, (c01 >>> 16) & 0xFF, (c11 >>> 16) & 0xFF, tx, ty);
        int g = bilerpChannel((c00 >>> 8)  & 0xFF, (c10 >>> 8)  & 0xFF, (c01 >>> 8)  & 0xFF, (c11 >>> 8)  & 0xFF, tx, ty);
        int b = bilerpChannel( c00         & 0xFF,  c10         & 0xFF,  c01         & 0xFF,  c11         & 0xFF, tx, ty);

        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int bilerpChannel(int c00, int c10, int c01, int c11, float tx, float ty) {
        float top = lerp(c00, c10, tx);
        float bot = lerp(c01, c11, tx);
        return clampInt(Math.round(lerp(top, bot, ty)), 0, 255);
    }

    // =================================================
    // ADVANCED SAMPLING
    // =================================================

    public static float sampleNormalizedHeightBilinear(
            BufferedImage img,
            float x,
            float y
    ) {
        if (img == null) return 0f;

        int w = img.getWidth();
        int h = img.getHeight();
        if (w <= 0 || h <= 0) return 0f;

        float cx = clamp(x, 0f, w - 1f);
        float cy = clamp(y, 0f, h - 1f);

        int x0 = (int) Math.floor(cx);
        int y0 = (int) Math.floor(cy);
        int x1 = Math.min(w - 1, x0 + 1);
        int y1 = Math.min(h - 1, y0 + 1);

        float tx = cx - x0;
        float ty = cy - y0;

        float h00 = sampleNormalizedHeightNearest(img, x0, y0);
        float h10 = sampleNormalizedHeightNearest(img, x1, y0);
        float h01 = sampleNormalizedHeightNearest(img, x0, y1);
        float h11 = sampleNormalizedHeightNearest(img, x1, y1);

        float hx0 = lerp(h00, h10, tx);
        float hx1 = lerp(h01, h11, tx);

        return lerp(hx0, hx1, ty);
    }

    public static float sampleSmoothedNormalizedHeight(
            BufferedImage img,
            float x,
            float y,
            int radius
    ) {
        if (img == null) return 0f;
        if (radius <= 0) {
            return sampleNormalizedHeightBilinear(img, x, y);
        }

        float centerWeight = 4f;
        float total = 0f;
        float weightSum = 0f;

        total += sampleNormalizedHeightBilinear(img, x, y) * centerWeight;
        weightSum += centerWeight;

        for (int dy = -radius; dy <= radius; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                if (dx == 0 && dy == 0) continue;

                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                float weight = 1f / (1f + dist);

                total += sampleNormalizedHeightBilinear(img, x + dx, y + dy) * weight;
                weightSum += weight;
            }
        }

        if (weightSum <= 0f) {
            return sampleNormalizedHeightBilinear(img, x, y);
        }

        return total / weightSum;
    }

    public static float sampleNormalizedHeightNearest(
            BufferedImage img,
            int x,
            int y
    ) {
        if (img == null) return 0f;

        int px = clampInt(x, 0, img.getWidth() - 1);
        int py = clampInt(y, 0, img.getHeight() - 1);

        int argb = img.getRGB(px, py);
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;

        return (r + g + b) / (255f * 3f);
    }

    /**
     * Échantillonne la heightmap dans l'espace CARTE (coordonnées de la map rendue),
     * en appliquant le même recalage que buildRegisteredScaledImage(...).
     *
     * @param mapX     coordonnée x dans la carte rendue
     * @param mapY     coordonnée y dans la carte rendue
     * @param targetW  largeur de la carte rendue
     * @param targetH  hauteur de la carte rendue
     * @return hauteur normalisée 0..1
     */
    public static float sampleRegisteredNormalizedHeightAt(
            int mapX,
            int mapY,
            int targetW,
            int targetH
    ) {
        ensureLoaded();
        if (heightmap == null) return 0f;
        if (targetW <= 0 || targetH <= 0) return 0f;

        float scaleX = Math.max(0.0001f, ReliefConfig.HEIGHTMAP_SCALE_X);
        float scaleY = Math.max(0.0001f, ReliefConfig.HEIGHTMAP_SCALE_Y);
        float offsetX = ReliefConfig.HEIGHTMAP_OFFSET_X;
        float offsetY = ReliefConfig.HEIGHTMAP_OFFSET_Y;

        float nx = (targetW <= 1) ? 0f : (mapX / (float) (targetW - 1));
        float ny = (targetH <= 1) ? 0f : (mapY / (float) (targetH - 1));

        float sx = nx * (heightmap.getWidth() - 1);
        float sy = ny * (heightmap.getHeight() - 1);

        sx = applyScaleAroundCenter(sx, heightmap.getWidth() - 1, scaleX);
        sy = applyScaleAroundCenter(sy, heightmap.getHeight() - 1, scaleY);

        sx -= offsetX;
        sy -= offsetY;

        return sampleNormalizedHeightBilinear(heightmap, sx, sy);
    }

    /**
     * Version debug/tooltip : retourne une hauteur "z" en unités 0..255
     * au lieu de 0..1, ce qui peut être plus lisible selon l'usage.
     */
    public static int sampleRegisteredHeight255At(
            int mapX,
            int mapY,
            int targetW,
            int targetH
    ) {
        return Math.round(
                sampleRegisteredNormalizedHeightAt(mapX, mapY, targetW, targetH) * 255f
        );
    }

    private static int clampInt(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }
}