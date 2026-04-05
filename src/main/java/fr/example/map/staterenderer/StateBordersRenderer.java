package fr.example.map.staterenderer;

import fr.example.map.State;

import java.awt.image.BufferedImage;
import java.util.*;

public final class StateBordersRenderer {

    private static final int BORDER_COLOR = 0xFF000000;

    private final Map<Integer, List<int[]>> cantonBorderPixels = new HashMap<>();

    public void render(
            BufferedImage politicalMap,
            StateColorRenderer color
    ) {
        render(politicalMap, color, true);
    }

    /**
     * @param bakeIntoPoliticalMap
     * true  = peint les frontières noires dans la politicalMap
     * false = calcule uniquement les border pixels runtime
     */
    public void render(
            BufferedImage politicalMap,
            StateColorRenderer color,
            boolean bakeIntoPoliticalMap
    ) {

        cantonBorderPixels.clear();

        Map<Integer, List<int[]>> cantonPixels =
                color.getCantonPixels();

        for (Map.Entry<Integer, List<int[]>> e : cantonPixels.entrySet()) {
            int canton = e.getKey();
            List<int[]> pixels = e.getValue();

            List<int[]> borders = new ArrayList<>();
            for (int[] p : pixels) {
                if (p == null || p.length < 2) continue;
                if (isCantonBorder4N(color, p[0], p[1], canton)) {
                    borders.add(p);
                }
            }
            cantonBorderPixels.put(canton, borders);
        }

        drawStateBordersContinuous(politicalMap, color, bakeIntoPoliticalMap);
    }

    // =================================================
    // CANTON BORDER DETECTION — 4-VOISINS
    // =================================================
    private boolean isCantonBorder4N(
            StateColorRenderer color,
            int x, int y, int canton
    ) {
        return !Objects.equals(color.getCantonAt(x + 1, y), canton)
                || !Objects.equals(color.getCantonAt(x - 1, y), canton)
                || !Objects.equals(color.getCantonAt(x, y + 1), canton)
                || !Objects.equals(color.getCantonAt(x, y - 1), canton);
    }

    // =================================================
    // FRONTIÈRES ÉTAT/ÉTAT CONTINUES
    // =================================================
    private void drawStateBordersContinuous(
            BufferedImage map,
            StateColorRenderer color,
            boolean bakeIntoPoliticalMap
    ) {
        int w = map.getWidth();
        int h = map.getHeight();

        for (int y = 0; y < h - 1; y++) {
            for (int x = 0; x < w - 1; x++) {

                State a = color.getStateAt(x, y);
                if (a == null) continue;

                State right = color.getStateAt(x + 1, y);
                State down  = color.getStateAt(x, y + 1);

                if (right != null && a != right) {
                    if (shouldDrawBorderBetween(a, right)) {
                        a.addBorderPixel(x, y);
                        if (bakeIntoPoliticalMap) {
                            map.setRGB(x, y, BORDER_COLOR);
                        }
                    }
                }

                if (down != null && a != down) {
                    if (shouldDrawBorderBetween(a, down)) {
                        a.addBorderPixel(x, y);
                        if (bakeIntoPoliticalMap) {
                            map.setRGB(x, y, BORDER_COLOR);
                        }
                    }
                }
            }
        }
    }

    /**
     * Règle:
     * - trace partout sauf entre OCEAN et OCEAN
     * - LAKE est "water-like", mais on veut tracer LAKE<->OCEAN
     */
    private boolean shouldDrawBorderBetween(State a, State b) {
        if (a == null || b == null) return false;

        boolean aPureOcean = isPureOcean(a);
        boolean bPureOcean = isPureOcean(b);

        if (aPureOcean && bPureOcean) return false;

        return true;
    }

    private boolean isPureOcean(State s) {
        if (s == null) return false;
        String t = s.getType();
        if (t == null) return false;
        return "ocean".equalsIgnoreCase(t.trim());
    }

    public List<int[]> getCantonBorderPixels(int canton) {
        return cantonBorderPixels.get(canton);
    }
}