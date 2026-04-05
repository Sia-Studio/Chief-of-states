// file: src/main/java/fr/example/map/rivers/RiverDef.java
package fr.example.map.rivers;

public final class RiverDef {

    private final int r;
    private final int g;
    private final int b;

    private final String id;
    private final String displayName;

    private final float colorLevel;
    private final float depthLevel;

    public RiverDef(
            int r,
            int g,
            int b,
            String id,
            String displayName,
            float colorLevel,
            float depthLevel
    ) {
        this.r = clamp255(r);
        this.g = clamp255(g);
        this.b = clamp255(b);
        this.id = id == null ? "" : id.trim();
        this.displayName = displayName == null ? "" : displayName.trim();
        this.colorLevel = clamp01(colorLevel);
        this.depthLevel = clamp01(depthLevel);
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

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public float getColorLevel() {
        return colorLevel;
    }

    public float getDepthLevel() {
        return depthLevel;
    }

    public int rgbKey() {
        return ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
    }

    private static int clamp255(int v) {
        return Math.max(0, Math.min(255, v));
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    @Override
    public String toString() {
        return "RiverDef{" +
                "r=" + r +
                ", g=" + g +
                ", b=" + b +
                ", id='" + id + '\'' +
                ", displayName='" + displayName + '\'' +
                ", colorLevel=" + colorLevel +
                ", depthLevel=" + depthLevel +
                '}';
    }
}