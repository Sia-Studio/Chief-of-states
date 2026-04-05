package fr.example.relief.terrain;

import org.lwjgl.BufferUtils;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.nio.ByteBuffer;

import static org.lwjgl.opengl.GL11.*;

public final class TerrainService {

    private static final String DEFAULT_TERRAIN_BMP =
            "resources_ldn/map/terrain/terrain.bmp";

    private static final String DEFAULT_TERRAIN_CSV =
            "resources_ldn/map/terrain/terrain.csv";

    private static final String DEFAULT_TEXTURES_DIR =
            "resources_ldn/map/terrain";

    private static TerrainRegistry registry = new TerrainRegistry();
    private static TerrainMap terrainMap = new TerrainMap();
    private static TerrainTextureAtlas atlas = new TerrainTextureAtlas();

    private static boolean loaded = false;

    private static BufferedImage cachedIndexImage;
    private static int cachedIndexW = -1;
    private static int cachedIndexH = -1;
    private static int cachedIndexTextureId = 0;

    private TerrainService() {}

    public static void ensureLoaded() {
        if (loaded) return;
        reload(DEFAULT_TERRAIN_BMP, DEFAULT_TERRAIN_CSV, DEFAULT_TEXTURES_DIR);
    }

    public static void reload(String bmpPath, String csvPath) {
        reload(bmpPath, csvPath, DEFAULT_TEXTURES_DIR);
    }

    public static void reload(String bmpPath, String csvPath, String texturesDir) {
        destroyIndexTexture();

        registry = TerrainRegistry.load(csvPath);

        TerrainMap map = new TerrainMap();
        map.load(bmpPath);
        terrainMap = map;

        atlas = new TerrainTextureAtlas();
        if (!registry.isEmpty()) {
            atlas.buildFromRegistry(registry, texturesDir);
        }

        cachedIndexImage = null;
        cachedIndexW = -1;
        cachedIndexH = -1;

        loaded = true;

        System.out.println(
                "[TERRAIN] service loaded"
                        + " | registry=" + registry.size()
                        + " | bmpLoaded=" + terrainMap.isLoaded()
                        + " | bmp=" + terrainMap.getWidth() + "x" + terrainMap.getHeight()
                        + " | atlasBuilt=" + atlas.isBuilt()
        );
    }

    public static boolean isLoaded() {
        return loaded
                && terrainMap != null
                && terrainMap.isLoaded()
                && registry != null
                && !registry.isEmpty();
    }

    public static boolean isAtlasReady() {
        ensureLoaded();
        return atlas != null && atlas.isBuilt();
    }

    public static TerrainRegistry getRegistry() {
        ensureLoaded();
        return registry;
    }

    public static TerrainMap getTerrainMap() {
        ensureLoaded();
        return terrainMap;
    }

    public static TerrainTextureAtlas getAtlas() {
        ensureLoaded();
        return atlas;
    }

    public static TerrainType getTerrainTypeAt(int x, int y) {
        ensureLoaded();
        if (terrainMap == null || !terrainMap.isLoaded()) return null;
        if (registry == null || registry.isEmpty()) return null;

        int key = terrainMap.getRgbKeyAt(x, y);
        return registry.getByKey(key);
    }

    public static TerrainType getTerrainTypeAtNormalized(float u, float v) {
        ensureLoaded();
        if (terrainMap == null || !terrainMap.isLoaded()) return null;

        int w = terrainMap.getWidth();
        int h = terrainMap.getHeight();
        if (w <= 0 || h <= 0) return null;

        int x = Math.max(0, Math.min(w - 1, Math.round(u * (w - 1))));
        int y = Math.max(0, Math.min(h - 1, Math.round(v * (h - 1))));
        return getTerrainTypeAt(x, y);
    }

    public static String getTextureNameAt(int x, int y) {
        TerrainType type = getTerrainTypeAt(x, y);
        return type != null ? type.getTexture() : null;
    }

    public static BufferedImage getScaledTerrainMap(int width, int height) {
        ensureLoaded();
        if (terrainMap == null) return null;
        return terrainMap.scaledTo(width, height);
    }

    public static BufferedImage getTerrainIndexImage(int width, int height) {
        ensureLoaded();

        int w = Math.max(1, width);
        int h = Math.max(1, height);

        if (cachedIndexImage != null && cachedIndexW == w && cachedIndexH == h) {
            return cachedIndexImage;
        }

        if (terrainMap == null || !terrainMap.isLoaded() || registry == null || registry.isEmpty()) {
            cachedIndexImage = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            cachedIndexW = w;
            cachedIndexH = h;
            return cachedIndexImage;
        }

        cachedIndexImage = terrainMap.buildAtlasIndexImage(w, h, registry);
        cachedIndexW = w;
        cachedIndexH = h;

        System.out.println("[TERRAIN] terrain index image built " + w + "x" + h);
        return cachedIndexImage;
    }

    public static int getOrCreateTerrainIndexTexture(int width, int height) {
        ensureLoaded();

        int w = Math.max(1, width);
        int h = Math.max(1, height);

        if (cachedIndexTextureId > 0 && cachedIndexW == w && cachedIndexH == h) {
            return cachedIndexTextureId;
        }

        BufferedImage img = getTerrainIndexImage(w, h);
        if (img == null) return 0;

        destroyIndexTexture();

        cachedIndexTextureId = uploadTextureNearestClamp(img);
        cachedIndexW = w;
        cachedIndexH = h;

        System.out.println("[TERRAIN] terrain index texture built texId=" + cachedIndexTextureId + " " + w + "x" + h);
        return cachedIndexTextureId;
    }

    public static void invalidateIndexCache() {
        cachedIndexImage = null;
        cachedIndexW = -1;
        cachedIndexH = -1;
        destroyIndexTexture();
    }

    private static void destroyIndexTexture() {
        if (cachedIndexTextureId > 0) {
            glDeleteTextures(cachedIndexTextureId);
            cachedIndexTextureId = 0;
        }
    }

    private static int uploadTextureNearestClamp(BufferedImage img) {
        int tex = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, tex);

        int w = img.getWidth();
        int h = img.getHeight();

        int[] src = img.getRaster().getDataBuffer() instanceof DataBufferInt
                ? ((DataBufferInt) img.getRaster().getDataBuffer()).getData()
                : null;

        ByteBuffer buf = BufferUtils.createByteBuffer(w * h * 4);

        if (src != null) {
            for (int argb : src) {
                buf.put((byte) ((argb >> 16) & 0xFF));
                buf.put((byte) ((argb >> 8) & 0xFF));
                buf.put((byte) (argb & 0xFF));
                buf.put((byte) ((argb >> 24) & 0xFF));
            }
        } else {
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int argb = img.getRGB(x, y);
                    buf.put((byte) ((argb >> 16) & 0xFF));
                    buf.put((byte) ((argb >> 8) & 0xFF));
                    buf.put((byte) (argb & 0xFF));
                    buf.put((byte) ((argb >> 24) & 0xFF));
                }
            }
        }

        buf.flip();

        glTexImage2D(
                GL_TEXTURE_2D,
                0,
                GL_RGBA,
                w,
                h,
                0,
                GL_RGBA,
                GL_UNSIGNED_BYTE,
                buf
        );

        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP);

        return tex;
    }
}