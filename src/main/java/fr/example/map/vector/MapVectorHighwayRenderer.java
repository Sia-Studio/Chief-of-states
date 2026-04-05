// file: src/main/java/fr/example/map/vector/MapVectorHighwayRenderer.java
package fr.example.map.vector;

import fr.example.map.mappanelgroup.MapPanelTextureSupport;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;

import static org.lwjgl.opengl.GL11.glDeleteTextures;

public final class MapVectorHighwayRenderer {

    private final VectorRibbonMeshBuilder meshBuilder = new VectorRibbonMeshBuilder();
    private final VectorTexturedRibbonLayer layer = new VectorTexturedRibbonLayer();
    private final MapPanelTextureSupport textures = new MapPanelTextureSupport();

    private final float halfWidthWorld;
    private final float textureRepeatWorld;

    private int asphaltTextureId;

    public MapVectorHighwayRenderer(
            String asphaltTexturePath,
            float halfWidthWorld,
            float textureRepeatWorld
    ) {
        this.halfWidthWorld = Math.max(0.01f, halfWidthWorld);
        this.textureRepeatWorld = Math.max(0.01f, textureRepeatWorld);
        this.asphaltTextureId = loadTextureSafe(asphaltTexturePath);
    }

    public void rebuild(List<List<int[]>> polylines) {
        float[] mesh = meshBuilder.buildTexturedRibbon(
                polylines,
                halfWidthWorld,
                textureRepeatWorld
        );
        layer.upload(mesh);

        System.out.println("[VECTOR][HIGHWAY] rebuild vertexCount=" + layer.getVertexCount());
    }

    public void render(float zoom) {
        layer.render(asphaltTextureId, 1f);
    }

    public void dispose() {
        layer.destroy();
        if (asphaltTextureId != 0) {
            glDeleteTextures(asphaltTextureId);
            asphaltTextureId = 0;
        }
    }

    private int loadTextureSafe(String path) {
        try {
            File f = new File(path);
            if (!f.exists()) {
                System.err.println("[VECTOR][HIGHWAY] missing texture: " + path);
                return uploadFallbackTexture();
            }

            BufferedImage img = ImageIO.read(f);
            if (img == null) {
                System.err.println("[VECTOR][HIGHWAY] failed read texture: " + path);
                return uploadFallbackTexture();
            }

            int tex = textures.uploadTextureRepeatLinear(img);
            System.out.println("[VECTOR][HIGHWAY] loaded asphalt texture texId=" + tex
                    + " size=" + img.getWidth() + "x" + img.getHeight());
            return tex;

        } catch (Exception e) {
            System.err.println("[VECTOR][HIGHWAY] load texture failed: " + e.getMessage());
            return uploadFallbackTexture();
        }
    }

    private int uploadFallbackTexture() {
        BufferedImage img = new BufferedImage(4, 4, BufferedImage.TYPE_INT_ARGB);

        int c1 = 0xFF8E8A84;
        int c2 = 0xFF7F7A73;

        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 4; x++) {
                img.setRGB(x, y, ((x + y) & 1) == 0 ? c1 : c2);
            }
        }

        int tex = textures.uploadTextureRepeatLinear(img);
        System.out.println("[VECTOR][HIGHWAY] using fallback asphalt texture texId=" + tex);
        return tex;
    }
}