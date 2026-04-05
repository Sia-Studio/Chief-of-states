package fr.example.render;

public class ColorUtils {

    public static float[] hexToRGB(String hex) {
        if (hex == null || !hex.startsWith("#"))
            return new float[]{1f, 1f, 1f};

        int rgb = Integer.parseInt(hex.substring(1), 16);

        float r = ((rgb >> 16) & 0xFF) / 255f;
        float g = ((rgb >> 8) & 0xFF) / 255f;
        float b = (rgb & 0xFF) / 255f;

        return new float[]{r, g, b};
    }
}
