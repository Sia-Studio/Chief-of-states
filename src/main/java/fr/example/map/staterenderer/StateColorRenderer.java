// file: src/main/java/fr/example/map/staterenderer/StateColorRenderer.java
package fr.example.map.staterenderer;

import fr.example.map.State;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;

public final class StateColorRenderer {

    private static final String CANTON_BMP =
            "resources_ldn/map/cantons/cantons.bmp";

    private static final int DEFAULT_COLOR = 0xFF777777;
    private static final int TRANSPARENT   = 0x00000000;

    // =================================================
    // CACHED RASTER SOURCE
    // =================================================
    private static BufferedImage CACHED_CANTON_IMG;

    private static BufferedImage getOrLoadCantonImage() throws Exception {
        if (CACHED_CANTON_IMG == null) {
            CACHED_CANTON_IMG = ImageIO.read(new File(CANTON_BMP));
            System.out.println("[STATECOLOR] canton bmp loaded once: "
                    + CACHED_CANTON_IMG.getWidth() + "x" + CACHED_CANTON_IMG.getHeight());
        }
        return CACHED_CANTON_IMG;
    }

    private BufferedImage cantonImg;

    private Map<Integer, Integer> rgbToCantonId;
    private final Map<Integer, State> cantonToState = new HashMap<>();
    private final Map<Integer, List<int[]>> cantonPixels = new HashMap<>();

    public BufferedImage render(
            Map<String, State> states,
            Map<Integer, Integer> rgbToCantonId,
            Map<String, Integer> ownerColors
    ) throws Exception {

        this.rgbToCantonId = (rgbToCantonId != null) ? rgbToCantonId : Collections.emptyMap();
        cantonToState.clear();
        cantonPixels.clear();

        if (states != null) {
            for (State state : states.values()) {
                if (state == null) continue;

                state.getHoverPixels().clear();
                state.getBorderPixels().clear();

                for (Integer canton : state.getCantons()) {
                    if (canton == null) continue;
                    cantonToState.put(canton, state);
                }
            }
        }

        cantonImg = getOrLoadCantonImage();

        int w = cantonImg.getWidth();
        int h = cantonImg.getHeight();

        BufferedImage politicalMap =
                new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {

                int rgb = cantonImg.getRGB(x, y) & 0xFFFFFF;
                Integer canton = this.rgbToCantonId.get(rgb);

                State state = (canton != null)
                        ? cantonToState.get(canton)
                        : null;

                if (state == null || canton == null) {
                    politicalMap.setRGB(x, y, TRANSPARENT);
                    continue;
                }

                cantonPixels
                        .computeIfAbsent(canton, k -> new ArrayList<>())
                        .add(new int[]{x, y});

                state.addHoverPixel(x, y);

                if (state.isOcean()) {
                    politicalMap.setRGB(x, y, TRANSPARENT);
                } else {
                    int color = (ownerColors != null)
                            ? ownerColors.getOrDefault(state.getOwner(), DEFAULT_COLOR)
                            : DEFAULT_COLOR;

                    color |= 0xFF000000;
                    politicalMap.setRGB(x, y, color);
                }
            }
        }

        return politicalMap;
    }

    public BufferedImage getCantonImage() {
        return cantonImg;
    }

    public Map<Integer, List<int[]>> getCantonPixels() {
        return cantonPixels;
    }

    public State getStateAt(int x, int y) {
        if (cantonImg == null) return null;
        if (x < 0 || y < 0
                || x >= cantonImg.getWidth()
                || y >= cantonImg.getHeight()) {
            return null;
        }

        int rgb = cantonImg.getRGB(x, y) & 0xFFFFFF;
        Integer canton = (rgbToCantonId != null) ? rgbToCantonId.get(rgb) : null;
        return canton != null ? cantonToState.get(canton) : null;
    }

    public Integer getCantonAt(int x, int y) {
        if (cantonImg == null
                || x < 0 || y < 0
                || x >= cantonImg.getWidth()
                || y >= cantonImg.getHeight()) {
            return null;
        }

        int rgb = cantonImg.getRGB(x, y) & 0xFFFFFF;
        return (rgbToCantonId != null) ? rgbToCantonId.get(rgb) : null;
    }
}