// file: src/main/java/fr/example/map/heightmap/HeightmapOverlayRenderer.java
package fr.example.map.heightmap;

import fr.example.map.State;
import fr.example.map.StateMapRenderer;
import fr.example.map.cantons.CantonType;
import fr.example.relief.ReliefConfig;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.Map;

/**
 * Relief 2D type HOI4 :
 * - parfaitement aligné à la carte
 * - eau masquée
 * - hauts plus clairs
 * - bas plus sombres
 * - direction de lumière stable
 * - contraste renforcé pour une meilleure sensation de volume
 *
 * IMPORTANT :
 * - aucun tilt géométrique réel
 * - aucun impact sur le picking raster
 */
public final class HeightmapOverlayRenderer {

    private HeightmapOverlayRenderer() {}

    public static BufferedImage buildOverlay(
            BufferedImage heightmap,
            StateMapRenderer renderer,
            Map<Integer, CantonType> cantonTypes
    ) {
        if (heightmap == null) return null;

        int w = heightmap.getWidth();
        int h = heightmap.getHeight();

        BufferedImage overlay =
                new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);

        int[] dst =
                ((DataBufferInt) overlay.getRaster().getDataBuffer()).getData();

        float lx = ReliefConfig.OVERLAY_LIGHT_DIR_X;
        float ly = ReliefConfig.OVERLAY_LIGHT_DIR_Y;
        float lz = ReliefConfig.OVERLAY_LIGHT_DIR_Z;

        float llen = (float) Math.sqrt(lx * lx + ly * ly + lz * lz);
        if (llen <= 0.000001f) {
            lx = -0.82f;
            ly = -0.28f;
            lz =  0.50f;
            llen = (float) Math.sqrt(lx * lx + ly * ly + lz * lz);
        }
        lx /= llen;
        ly /= llen;
        lz /= llen;

        float d = Math.max(0.5f, ReliefConfig.OVERLAY_SAMPLE_DISTANCE);
        float slopeStrength = Math.max(0.0001f, ReliefConfig.OVERLAY_SLOPE_STRENGTH);

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {

                int idx = y * w + x;

                if (isWater(renderer, cantonTypes, x, y)) {
                    dst[idx] = 0x00000000;
                    continue;
                }

                float hL = sampleHeight01(heightmap, x - d, y);
                float hR = sampleHeight01(heightmap, x + d, y);
                float hU = sampleHeight01(heightmap, x, y - d);
                float hD = sampleHeight01(heightmap, x, y + d);
                float hC = sampleHeight01(heightmap, x, y);

                // Échantillonnage plus large pour donner des reliefs
                // plus "larges" et plus lisibles façon HOI4.
                float hLL = sampleHeight01(heightmap, x - d * 2.0f, y);
                float hRR = sampleHeight01(heightmap, x + d * 2.0f, y);
                float hUU = sampleHeight01(heightmap, x, y - d * 2.0f);
                float hDD = sampleHeight01(heightmap, x, y + d * 2.0f);

                // pente locale
                float dxLocal = (hR - hL) * slopeStrength;
                float dyLocal = (hD - hU) * slopeStrength;

                // pente large
                float dxWide = (hRR - hLL) * slopeStrength * 0.65f;
                float dyWide = (hDD - hUU) * slopeStrength * 0.65f;

                // mix local + large pour éviter un relief trop bruité
                float dx = dxLocal * 0.62f + dxWide * 0.38f;
                float dy = dyLocal * 0.62f + dyWide * 0.38f;

                // légère anisotropie visuelle pour donner une sensation
                // de relief plus "incliné" sans toucher à la géométrie.
                dx *= 1.12f;
                dy *= 0.92f;

                // normale 2D->3D
                float nx = -dx;
                float ny = -dy;
                float nz = 1.0f;

                float nLen = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                if (nLen <= 0.000001f) {
                    nx = 0f;
                    ny = 0f;
                    nz = 1f;
                } else {
                    nx /= nLen;
                    ny /= nLen;
                    nz /= nLen;
                }

                float diffuse = clamp(nx * lx + ny * ly + nz * lz, -1f, 1f);

                // Exposition lumière
                float lit  = clamp((diffuse - 0.04f) / 0.96f, 0f, 1f);
                float dark = clamp((-diffuse + 0.02f) / 0.98f, 0f, 1f);

                // Influence altitude :
                // haut => plus clair
                // bas  => plus sombre
                float heightBright = hC * ReliefConfig.OVERLAY_HEIGHT_BRIGHTNESS;
                float heightDark   = (1f - hC) * ReliefConfig.OVERLAY_HEIGHT_DARKNESS;

                // relief local
                float slope = 1f - clamp(Math.abs(nz), 0f, 1f);

                // renforcement des crêtes / talwegs
                float ridge = clamp((hC - 0.58f) / 0.42f, 0f, 1f);
                float basin = clamp((0.42f - hC) / 0.42f, 0f, 1f);

                float highlight =
                        lit * ReliefConfig.OVERLAY_HIGHLIGHT_STRENGTH
                                + heightBright
                                + slope * 0.16f
                                + ridge * 0.10f;

                float shadow =
                        dark * ReliefConfig.OVERLAY_SHADOW_STRENGTH
                                + heightDark
                                + slope * 0.14f
                                + basin * 0.08f;

                // adoucit un peu les plaines / faibles pentes pour éviter
                // que toute la carte soit "sale"
                float plainsFade = clamp((slope - 0.015f) / 0.20f, 0f, 1f);
                highlight *= plainsFade;
                shadow *= plainsFade;

                highlight = clamp(highlight, 0f, 1f);
                shadow = clamp(shadow, 0f, 1f);

                int highlightAlpha = clampInt(
                        Math.round(highlight * ReliefConfig.OVERLAY_HIGHLIGHT_ALPHA_MAX),
                        0,
                        255
                );

                int shadowAlpha = clampInt(
                        Math.round(shadow * ReliefConfig.OVERLAY_SHADOW_ALPHA_MAX),
                        0,
                        255
                );

                // Choix pragmatique :
                // - highlight blanc si dominant
                // - ombre noire sinon
                if (highlightAlpha >= shadowAlpha) {
                    dst[idx] = (highlightAlpha << 24) | 0xFFFFFF;
                } else {
                    dst[idx] = (shadowAlpha << 24);
                }
            }
        }

        return overlay;
    }

    private static boolean isWater(
            StateMapRenderer renderer,
            Map<Integer, CantonType> types,
            int x,
            int y
    ) {
        if (renderer != null) {

            State s = renderer.getStateAtPixel(x, y);
            if (s != null && s.isOcean()) return true;

            Integer canton = renderer.getCantonAtPixel(x, y);
            if (canton != null && types != null) {
                CantonType t = types.get(canton);
                if (t != null && t.isOcean()) return true;
            }
        }

        return false;
    }

    private static float sampleHeight01(BufferedImage img, float x, float y) {
        int w = img.getWidth();
        int h = img.getHeight();

        float cx = clamp(x, 0f, w - 1f);
        float cy = clamp(y, 0f, h - 1f);

        int x0 = (int) Math.floor(cx);
        int y0 = (int) Math.floor(cy);
        int x1 = Math.min(w - 1, x0 + 1);
        int y1 = Math.min(h - 1, y0 + 1);

        float tx = cx - x0;
        float ty = cy - y0;

        float h00 = gray01(img.getRGB(x0, y0));
        float h10 = gray01(img.getRGB(x1, y0));
        float h01 = gray01(img.getRGB(x0, y1));
        float h11 = gray01(img.getRGB(x1, y1));

        float hx0 = lerp(h00, h10, tx);
        float hx1 = lerp(h01, h11, tx);

        return lerp(hx0, hx1, ty);
    }

    private static float gray01(int argb) {
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        return (r + g + b) / (255f * 3f);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    private static int clampInt(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
}