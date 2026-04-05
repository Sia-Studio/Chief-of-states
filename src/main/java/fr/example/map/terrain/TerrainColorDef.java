package fr.example.map.terrain;

public final class TerrainColorDef {

    private final int r;
    private final int g;
    private final int b;
    private final String texture;

    public TerrainColorDef(int r, int g, int b, String texture) {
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

    public int rgbKey() {
        return (r << 16) | (g << 8) | b;
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }

    @Override
    public String toString() {
        return "TerrainColorDef{" +
                "r=" + r +
                ", g=" + g +
                ", b=" + b +
                ", texture='" + texture + '\'' +
                '}';
    }
}