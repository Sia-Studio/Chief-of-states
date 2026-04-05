package fr.example.relief.terrain;

public final class TerrainType {

    private final int r;
    private final int g;
    private final int b;
    private final String texture;

    /**
     * Index de tile dans l'atlas.
     * -1 = non assigné
     */
    private int atlasIndex = -1;

    public TerrainType(int r, int g, int b, String texture) {
        this.r = clamp(r);
        this.g = clamp(g);
        this.b = clamp(b);
        this.texture = texture == null ? "" : texture.trim();
    }

    public int getR() {
        return r;
    }

    public int getG() {
        return g;
    }

    public int getB() {
        return b;
    }

    public String getTexture() {
        return texture;
    }

    public int getAtlasIndex() {
        return atlasIndex;
    }

    public void setAtlasIndex(int atlasIndex) {
        this.atlasIndex = atlasIndex;
    }

    public int rgbKey() {
        return ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }

    @Override
    public String toString() {
        return "TerrainType{" +
                "r=" + r +
                ", g=" + g +
                ", b=" + b +
                ", texture='" + texture + '\'' +
                ", atlasIndex=" + atlasIndex +
                '}';
    }
}