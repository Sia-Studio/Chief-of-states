// file: src/main/java/fr/example/map/rivers/RiverDataMap.java
package fr.example.map.rivers;

import java.awt.image.BufferedImage;

public final class RiverDataMap {

    private final int width;
    private final int height;

    private final float[] colorLevels;
    private final float[] depthLevels;
    private final float[] presence;

    public RiverDataMap(int width, int height) {
        this.width = Math.max(1, width);
        this.height = Math.max(1, height);

        int size = this.width * this.height;
        this.colorLevels = new float[size];
        this.depthLevels = new float[size];
        this.presence = new float[size];
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public void set(int x, int y, float colorLevel, float depthLevel, float present) {
        if (!inBounds(x, y)) return;
        int i = y * width + x;
        colorLevels[i] = clamp01(colorLevel);
        depthLevels[i] = clamp01(depthLevel);
        presence[i] = clamp01(present);
    }

    public float getColorLevelAt(int x, int y) {
        if (!inBounds(x, y)) return 0f;
        return colorLevels[y * width + x];
    }

    public float getDepthLevelAt(int x, int y) {
        if (!inBounds(x, y)) return 0f;
        return depthLevels[y * width + x];
    }

    public float getPresenceAt(int x, int y) {
        if (!inBounds(x, y)) return 0f;
        return presence[y * width + x];
    }

    public void blur(int radius) {
        if (radius <= 0) return;

        blurArray(colorLevels, radius);
        blurArray(depthLevels, radius);
        blurArray(presence, radius);
    }

    public BufferedImage buildShaderTextureImage() {
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int i = y * width + x;

                int r = toByte(colorLevels[i]);
                int g = toByte(depthLevels[i]);
                int b = 0;
                int a = toByte(presence[i]);

                int argb =
                        ((a & 0xFF) << 24) |
                                ((r & 0xFF) << 16) |
                                ((g & 0xFF) << 8) |
                                (b & 0xFF);

                out.setRGB(x, y, argb);
            }
        }

        return out;
    }

    public BufferedImage buildFlatOverlayImage() {
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int i = y * width + x;

                float p = presence[i];
                if (p <= 0.001f) {
                    out.setRGB(x, y, 0x00000000);
                    continue;
                }

                float c = colorLevels[i];
                int rr = toByte(0.08f + 0.08f * c);
                int gg = toByte(0.24f + 0.20f * c);
                int bb = toByte(0.42f + 0.35f * c);
                int aa = toByte(0.35f * p);

                int argb =
                        ((aa & 0xFF) << 24) |
                                ((rr & 0xFF) << 16) |
                                ((gg & 0xFF) << 8) |
                                (bb & 0xFF);

                out.setRGB(x, y, argb);
            }
        }

        return out;
    }

    private void blurArray(float[] src, int radius) {
        float[] tmp = src.clone();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                float total = 0f;
                float weightSum = 0f;

                for (int dy = -radius; dy <= radius; dy++) {
                    for (int dx = -radius; dx <= radius; dx++) {
                        int sx = clampInt(x + dx, 0, width - 1);
                        int sy = clampInt(y + dy, 0, height - 1);

                        float dist = (float) Math.sqrt(dx * dx + dy * dy);
                        float w = 1f / (1f + dist);

                        total += tmp[sy * width + sx] * w;
                        weightSum += w;
                    }
                }

                src[y * width + x] = (weightSum <= 0f) ? tmp[y * width + x] : (total / weightSum);
            }
        }
    }

    private boolean inBounds(int x, int y) {
        return x >= 0 && y >= 0 && x < width && y < height;
    }

    private int toByte(float v) {
        return Math.max(0, Math.min(255, Math.round(clamp01(v) * 255f)));
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    private static int clampInt(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
}