// file: src/main/java/fr/example/map/rivers/RiverService.java
package fr.example.map.rivers;

import java.awt.image.BufferedImage;

public final class RiverService {

    private static final String DEFAULT_RIVERS_BMP =
            "resources_ldn/map/rivers/rivers.bmp";

    private static final String DEFAULT_RIVERS_CSV =
            "resources_ldn/map/rivers/rivers.csv";

    private static RiverRegistry registry = new RiverRegistry();
    private static RiverMap riverMap = new RiverMap();
    private static boolean loaded = false;

    private static RiverDataMap cachedScaledData;
    private static BufferedImage cachedShaderTexture;
    private static BufferedImage cachedFlatOverlay;

    private static int cachedW = -1;
    private static int cachedH = -1;

    private RiverService() {}

    public static void ensureLoaded() {
        if (loaded) return;
        reload(DEFAULT_RIVERS_BMP, DEFAULT_RIVERS_CSV);
    }

    public static void reload(String bmpPath, String csvPath) {
        registry = RiverCsvLoader.load(csvPath);

        RiverMap map = new RiverMap();
        map.load(bmpPath);
        riverMap = map;

        cachedScaledData = null;
        cachedShaderTexture = null;
        cachedFlatOverlay = null;
        cachedW = -1;
        cachedH = -1;

        loaded = true;

        System.out.println(
                "[RIVERS] service loaded"
                        + " | defs=" + registry.size()
                        + " | bmpLoaded=" + riverMap.isLoaded()
                        + " | bmp=" + riverMap.getWidth() + "x" + riverMap.getHeight()
        );
    }

    public static boolean isLoaded() {
        return loaded
                && riverMap != null
                && riverMap.isLoaded()
                && registry != null
                && !registry.isEmpty();
    }

    public static RiverRegistry getRegistry() {
        ensureLoaded();
        return registry;
    }

    public static RiverMap getRiverMap() {
        ensureLoaded();
        return riverMap;
    }

    public static RiverDataMap getScaledData(int width, int height) {
        ensureLoaded();

        int w = Math.max(1, width);
        int h = Math.max(1, height);

        if (cachedScaledData != null && cachedW == w && cachedH == h) {
            return cachedScaledData;
        }

        RiverDataMap out = new RiverDataMap(w, h);

        if (riverMap == null || !riverMap.isLoaded() || registry == null || registry.isEmpty()) {
            cachedScaledData = out;
            cachedShaderTexture = out.buildShaderTextureImage();
            cachedFlatOverlay = out.buildFlatOverlayImage();
            cachedW = w;
            cachedH = h;
            return out;
        }

        BufferedImage scaled = riverMap.scaledTo(w, h);

        int known = 0;
        int unknown = 0;

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgbKey = scaled.getRGB(x, y) & 0xFFFFFF;

                RiverDef def = registry.getByRgbKey(rgbKey);
                if (def == null) {
                    unknown++;
                    out.set(x, y, 0f, 0f, 0f);
                    continue;
                }

                known++;
                out.set(
                        x, y,
                        def.getColorLevel(),
                        def.getDepthLevel(),
                        1f
                );
            }
        }

        // léger adoucissement pour élargir visuellement les berges
        out.blur(1);

        cachedScaledData = out;
        cachedShaderTexture = out.buildShaderTextureImage();
        cachedFlatOverlay = out.buildFlatOverlayImage();
        cachedW = w;
        cachedH = h;

        System.out.println(
                "[RIVERS] scaled data built "
                        + w + "x" + h
                        + " | known=" + known
                        + " | unknown=" + unknown
        );

        return out;
    }

    public static BufferedImage getShaderTextureImage(int width, int height) {
        getScaledData(width, height);
        return cachedShaderTexture;
    }

    public static BufferedImage getFlatOverlayImage(int width, int height) {
        getScaledData(width, height);
        return cachedFlatOverlay;
    }

    public static void invalidateCache() {
        cachedScaledData = null;
        cachedShaderTexture = null;
        cachedFlatOverlay = null;
        cachedW = -1;
        cachedH = -1;
    }
}