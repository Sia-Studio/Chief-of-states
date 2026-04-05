// file: src/main/java/fr/example/map/rivers/RiverMap.java
package fr.example.map.rivers;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

public final class RiverMap {

    private BufferedImage image;

    public boolean load(String bmpPath) {
        try {
            File f = new File(bmpPath);
            if (!f.exists()) {
                System.err.println("[RIVERS] bmp missing: " + bmpPath);
                image = null;
                return false;
            }

            image = ImageIO.read(f);
            if (image == null) {
                System.err.println("[RIVERS] bmp unreadable: " + bmpPath);
                return false;
            }

            System.out.println("[RIVERS] bmp loaded " + image.getWidth() + "x" + image.getHeight());
            return true;
        } catch (Exception e) {
            image = null;
            System.err.println("[RIVERS] bmp load failed: " + e.getMessage());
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

    private int sampleSourceIndex(float normalizedCenter, int srcSize) {
        if (srcSize <= 1) return 0;

        float src = normalizedCenter * srcSize - 0.5f;
        int idx = Math.round(src);
        if (idx < 0) idx = 0;
        if (idx >= srcSize) idx = srcSize - 1;
        return idx;
    }
}