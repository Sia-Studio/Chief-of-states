// file: src/main/java/fr/example/map/StateMapRenderer.java
package fr.example.map;

import fr.example.map.staterenderer.StateBordersRenderer;
import fr.example.map.staterenderer.StateColorRenderer;
import fr.example.map.vector.VectorContourExtractor;
import fr.example.map.vector.VectorShapeCacheService;
import fr.example.map.vector.VectorShapeRegistry;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Map;

public class StateMapRenderer {

    private static final int DEFAULT_COLOR = 0xFF777777;

    private BufferedImage politicalMap;

    private final StateColorRenderer colorRenderer =
            new StateColorRenderer();
    private final StateBordersRenderer bordersRenderer =
            new StateBordersRenderer();

    private final VectorContourExtractor contourExtractor =
            new VectorContourExtractor();

    private VectorShapeRegistry vectorShapes =
            new VectorShapeRegistry();

    // last refs utiles pour rebuild topo séparé
    private Map<String, State> lastStates;
    private Map<Integer, Integer> lastRgbToCantonId;
    private Map<String, Integer> lastOwnerColors;

    // mémorise si la political map actuelle contient des borders baked
    private boolean lastBakeBordersIntoPoliticalMap = true;

    public BufferedImage renderStates(
            Map<String, State> states,
            Map<Integer, Integer> rgbToCantonId,
            Map<String, Integer> ownerColors
    ) throws Exception {
        return renderStates(states, rgbToCantonId, ownerColors, true, true);
    }

    public BufferedImage renderStates(
            Map<String, State> states,
            Map<Integer, Integer> rgbToCantonId,
            Map<String, Integer> ownerColors,
            boolean bakeBordersIntoPoliticalMap
    ) throws Exception {
        return renderStates(states, rgbToCantonId, ownerColors, bakeBordersIntoPoliticalMap, true);
    }

    /**
     * @param rebuildVectorShapes true seulement si la topologie a changé
     */
    public BufferedImage renderStates(
            Map<String, State> states,
            Map<Integer, Integer> rgbToCantonId,
            Map<String, Integer> ownerColors,
            boolean bakeBordersIntoPoliticalMap,
            boolean rebuildVectorShapes
    ) throws Exception {

        this.lastStates = states;
        this.lastRgbToCantonId = rgbToCantonId;
        this.lastOwnerColors = ownerColors;
        this.lastBakeBordersIntoPoliticalMap = bakeBordersIntoPoliticalMap;

        politicalMap = colorRenderer.render(
                states,
                rgbToCantonId,
                ownerColors
        );

        // En mode vectoriel, la political map doit rester "flat fill only"
        // donc on ne dessine PAS de borders dans l'image.
        if (bakeBordersIntoPoliticalMap) {
            bordersRenderer.render(
                    politicalMap,
                    colorRenderer,
                    true
            );
        }

        if (rebuildVectorShapes) {
            rebuildVectorShapes();
        }

        return politicalMap;
    }

    public void rebuildVectorShapes() {
        if (lastStates == null) return;

        VectorShapeRegistry cached = null;
        try {
            cached = VectorShapeCacheService.tryLoad(
                    lastStates,
                    lastRgbToCantonId
            );
        } catch (Throwable t) {
            System.err.println("[VECTOR][CACHE] load failed: " + t.getMessage());
        }

        if (cached != null) {
            vectorShapes = cached;
            System.out.println("[VECTOR][CACHE] hit"
                    + " | cantonShapes=" + vectorShapes.getCantonShapes().size()
                    + " | stateShapes=" + vectorShapes.getAllStateShapes().size());
            return;
        }

        long t0 = System.nanoTime();
        vectorShapes = contourExtractor.extract(colorRenderer, lastStates);
        long t1 = System.nanoTime();

        System.out.println("[VECTOR][STATE_MAP] rebuildVectorShapes ms=" + ((t1 - t0) / 1_000_000.0)
                + " | cantonShapes=" + vectorShapes.getCantonShapes().size()
                + " | stateShapes=" + vectorShapes.getAllStateShapes().size());

        try {
            VectorShapeCacheService.save(
                    vectorShapes,
                    lastStates,
                    lastRgbToCantonId
            );
        } catch (Throwable t) {
            System.err.println("[VECTOR][CACHE] save failed: " + t.getMessage());
        }
    }

    public State getStateAtPixel(int x, int y) {
        return colorRenderer.getStateAt(x, y);
    }

    public Integer getCantonAtPixel(int x, int y) {
        return colorRenderer.getCantonAt(x, y);
    }

    public java.util.List<int[]> getCantonBorderPixels(int canton) {
        return bordersRenderer.getCantonBorderPixels(canton);
    }

    public int getMapWidth() {
        return politicalMap != null ? politicalMap.getWidth() : 0;
    }

    public int getMapHeight() {
        return politicalMap != null ? politicalMap.getHeight() : 0;
    }

    public BufferedImage getPoliticalMap() {
        return politicalMap;
    }

    public VectorShapeRegistry getVectorShapes() {
        return vectorShapes;
    }

    public DirtyRect updateOwnerForState(State state, Map<String, Integer> ownerColors) {
        if (politicalMap == null || state == null || state.isOcean()) return null;

        int color = ownerColors.getOrDefault(state.getOwner(), DEFAULT_COLOR) | 0xFF000000;

        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;

        Map<Integer, List<int[]>> cantonPixels = colorRenderer.getCantonPixels();
        for (Integer canton : state.getCantons()) {
            List<int[]> pix = cantonPixels.get(canton);
            if (pix == null) continue;

            for (int[] p : pix) {
                if (p == null || p.length < 2) continue;
                int x = p[0];
                int y = p[1];

                if (lastBakeBordersIntoPoliticalMap) {
                    List<int[]> borders = state.getBorderPixels();
                    if (borders != null && containsBorderPixel(borders, x, y)) {
                        continue;
                    }
                }

                politicalMap.setRGB(x, y, color);

                if (x < minX) minX = x;
                if (y < minY) minY = y;
                if (x > maxX) maxX = x;
                if (y > maxY) maxY = y;
            }
        }

        if (minX == Integer.MAX_VALUE) return null;
        return new DirtyRect(minX, minY, (maxX - minX + 1), (maxY - minY + 1));
    }

    private boolean containsBorderPixel(List<int[]> borders, int x, int y) {
        if (borders == null || borders.isEmpty()) return false;
        for (int[] p : borders) {
            if (p == null || p.length < 2) continue;
            if (p[0] == x && p[1] == y) return true;
        }
        return false;
    }

    public record DirtyRect(int x, int y, int w, int h) {}
}