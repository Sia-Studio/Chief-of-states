package fr.example.relief.terrain;

import org.lwjgl.BufferUtils;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.File;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.lwjgl.opengl.GL11.*;

public final class TerrainTextureAtlas {

    public static final class AtlasRegion {
        private final String textureName;
        private final int index;
        private final float u0;
        private final float v0;
        private final float u1;
        private final float v1;

        public AtlasRegion(String textureName, int index, float u0, float v0, float u1, float v1) {
            this.textureName = textureName;
            this.index = index;
            this.u0 = u0;
            this.v0 = v0;
            this.u1 = u1;
            this.v1 = v1;
        }

        public String getTextureName() {
            return textureName;
        }

        public int getIndex() {
            return index;
        }

        public float getU0() {
            return u0;
        }

        public float getV0() {
            return v0;
        }

        public float getU1() {
            return u1;
        }

        public float getV1() {
            return v1;
        }

        @Override
        public String toString() {
            return "AtlasRegion{" +
                    "textureName='" + textureName + '\'' +
                    ", index=" + index +
                    ", u0=" + u0 +
                    ", v0=" + v0 +
                    ", u1=" + u1 +
                    ", v1=" + v1 +
                    '}';
        }
    }

    private final Map<String, AtlasRegion> regions = new LinkedHashMap<>();
    private final Map<String, Integer> textureToIndex = new LinkedHashMap<>();

    private int textureId = 0;
    private int atlasWidth = 0;
    private int atlasHeight = 0;
    private int tileWidth = 0;
    private int tileHeight = 0;
    private int columns = 0;
    private int rows = 0;

    public void buildFromRegistry(TerrainRegistry registry, String texturesDirectory) {
        destroy();
        regions.clear();
        textureToIndex.clear();

        if (registry == null || registry.isEmpty()) {
            System.err.println("[TERRAIN][ATLAS] registry empty");
            return;
        }

        List<String> names = new ArrayList<>(registry.collectUniqueTextureNames());
        if (names.isEmpty()) {
            System.err.println("[TERRAIN][ATLAS] no texture names");
            return;
        }

        List<BufferedImage> loaded = new ArrayList<>();
        int maxW = 1;
        int maxH = 1;

        for (String name : names) {
            BufferedImage img = loadTextureSafe(texturesDirectory, name);
            if (img == null) {
                img = fallbackTile(64, 64);
            }
            loaded.add(img);
            maxW = Math.max(maxW, img.getWidth());
            maxH = Math.max(maxH, img.getHeight());
        }

        this.tileWidth = maxW;
        this.tileHeight = maxH;

        int count = names.size();
        this.columns = (int) Math.ceil(Math.sqrt(count));
        this.rows = (int) Math.ceil(count / (double) columns);

        this.atlasWidth = columns * tileWidth;
        this.atlasHeight = rows * tileHeight;

        BufferedImage atlas = new BufferedImage(
                atlasWidth,
                atlasHeight,
                BufferedImage.TYPE_INT_ARGB
        );

        Graphics2D g = atlas.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        for (int i = 0; i < count; i++) {
            String name = names.get(i);
            BufferedImage src = loaded.get(i);

            int col = i % columns;
            int row = i / columns;

            int x = col * tileWidth;
            int y = row * tileHeight;

            g.drawImage(src, x, y, tileWidth, tileHeight, null);

            float u0 = x / (float) atlasWidth;
            float v0 = y / (float) atlasHeight;
            float u1 = (x + tileWidth) / (float) atlasWidth;
            float v1 = (y + tileHeight) / (float) atlasHeight;

            AtlasRegion region = new AtlasRegion(name, i, u0, v0, u1, v1);
            regions.put(name, region);
            textureToIndex.put(name, i);
        }

        g.dispose();

        registry.applyAtlasIndices(textureToIndex);

        this.textureId = uploadAtlasTexture(atlas);

        System.out.println(
                "[TERRAIN][ATLAS] built"
                        + " | textures=" + count
                        + " | atlas=" + atlasWidth + "x" + atlasHeight
                        + " | tile=" + tileWidth + "x" + tileHeight
                        + " | grid=" + columns + "x" + rows
                        + " | texId=" + textureId
        );
    }

    public boolean isBuilt() {
        return textureId > 0 && !regions.isEmpty();
    }

    public int getTextureId() {
        return textureId;
    }

    public int getAtlasWidth() {
        return atlasWidth;
    }

    public int getAtlasHeight() {
        return atlasHeight;
    }

    public int getTileWidth() {
        return tileWidth;
    }

    public int getTileHeight() {
        return tileHeight;
    }

    public int getColumns() {
        return columns;
    }

    public int getRows() {
        return rows;
    }

    public AtlasRegion getRegion(String textureName) {
        return regions.get(textureName);
    }

    public Integer getIndexOfTexture(String textureName) {
        return textureToIndex.get(textureName);
    }

    public Map<String, AtlasRegion> getRegions() {
        return Map.copyOf(regions);
    }

    public Map<String, Integer> getTextureToIndex() {
        return Map.copyOf(textureToIndex);
    }

    public void bind() {
        glBindTexture(GL_TEXTURE_2D, textureId);
    }

    public void destroy() {
        if (textureId > 0) {
            glDeleteTextures(textureId);
            textureId = 0;
        }
        regions.clear();
        textureToIndex.clear();
        atlasWidth = 0;
        atlasHeight = 0;
        tileWidth = 0;
        tileHeight = 0;
        columns = 0;
        rows = 0;
    }

    private BufferedImage loadTextureSafe(String dir, String name) {
        try {
            File f = new File(dir, name);
            if (!f.exists()) {
                System.err.println("[TERRAIN][ATLAS] missing texture: " + f.getPath());
                return null;
            }
            BufferedImage img = ImageIO.read(f);
            if (img == null) {
                System.err.println("[TERRAIN][ATLAS] unreadable texture: " + f.getPath());
                return null;
            }
            return img;
        } catch (Exception e) {
            System.err.println("[TERRAIN][ATLAS] load failed " + name + ": " + e.getMessage());
            return null;
        }
    }

    private BufferedImage fallbackTile(int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new java.awt.Color(255, 0, 255, 255));
        g.fillRect(0, 0, w, h);
        g.setColor(new java.awt.Color(0, 0, 0, 255));
        g.drawLine(0, 0, w - 1, h - 1);
        g.drawLine(w - 1, 0, 0, h - 1);
        g.dispose();
        return img;
    }

    private int uploadAtlasTexture(BufferedImage img) {
        int tex = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, tex);

        int w = img.getWidth();
        int h = img.getHeight();

        int[] src = ((DataBufferInt) img.getRaster().getDataBuffer()).getData();
        ByteBuffer buf = BufferUtils.createByteBuffer(w * h * 4);

        for (int argb : src) {
            buf.put((byte) ((argb >> 16) & 0xFF));
            buf.put((byte) ((argb >> 8) & 0xFF));
            buf.put((byte) (argb & 0xFF));
            buf.put((byte) ((argb >> 24) & 0xFF));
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

        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP);

        return tex;
    }
}