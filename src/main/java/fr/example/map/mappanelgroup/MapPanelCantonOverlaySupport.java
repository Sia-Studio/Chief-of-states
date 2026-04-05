// file: src/main/java/fr/example/mappanelgroup/MapPanelCantonOverlaySupport.java
package fr.example.map.mappanelgroup;

import fr.example.map.StateMapRenderer;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;

public final class MapPanelCantonOverlaySupport {

    public static final class Run {
        public final int y;
        public final int x0;
        public final int x1;

        public Run(int y, int x0, int x1) {
            this.y = y;
            this.x0 = x0;
            this.x1 = x1;
        }
    }

    public static final class Rect {
        public int minX = Integer.MAX_VALUE;
        public int minY = Integer.MAX_VALUE;
        public int maxX = Integer.MIN_VALUE;
        public int maxY = Integer.MIN_VALUE;

        public void add(int x, int y) {
            if (x < minX) minX = x;
            if (y < minY) minY = y;
            if (x > maxX) maxX = x;
            if (y > maxY) maxY = y;
        }

        public boolean valid() {
            return minX <= maxX && minY <= maxY;
        }

        public int w() {
            return maxX - minX + 1;
        }

        public int h() {
            return maxY - minY + 1;
        }
    }

    private final String cantonBmpPath;
    private final StateMapRenderer renderer;
    private final Map<Integer, Integer> rgbToCantonId;

    private final Map<Integer, List<Run>> cantonRuns = new HashMap<>();
    private final Map<Integer, Rect> cantonBounds = new HashMap<>();

    public MapPanelCantonOverlaySupport(
            String cantonBmpPath,
            StateMapRenderer renderer,
            Map<Integer, Integer> rgbToCantonId
    ) {
        this.cantonBmpPath = cantonBmpPath;
        this.renderer = renderer;
        this.rgbToCantonId = rgbToCantonId;
    }

    public void buildCantonRunsAndBounds() {
        cantonRuns.clear();
        cantonBounds.clear();

        try {
            BufferedImage img = ImageIO.read(new File(cantonBmpPath));
            int w = img.getWidth();
            int h = img.getHeight();

            for (int y = 0; y < h; y++) {
                int runStartX = -1;
                int runCanton = -1;

                for (int x = 0; x < w; x++) {
                    int rgb = img.getRGB(x, y) & 0xFFFFFF;
                    Integer cid = rgbToCantonId.get(rgb);
                    int c = (cid == null ? -1 : cid);

                    if (c != runCanton) {
                        if (runCanton > 0 && runStartX != -1) {
                            cantonRuns.computeIfAbsent(runCanton, k -> new ArrayList<>())
                                    .add(new Run(y, runStartX, x - 1));
                        }
                        runCanton = c;
                        runStartX = (c > 0) ? x : -1;
                    }

                    if (c > 0) {
                        Rect r = cantonBounds.computeIfAbsent(c, k -> new Rect());
                        r.add(x, y);
                    }
                }

                if (runCanton > 0 && runStartX != -1) {
                    cantonRuns.computeIfAbsent(runCanton, k -> new ArrayList<>())
                            .add(new Run(y, runStartX, w - 1));
                }
            }

            System.out.println("[BUILD][MODE] cantonRuns=" + cantonRuns.size() + " bounds=" + cantonBounds.size());

        } catch (Exception e) {
            System.err.println("[BUILD][MODE] buildCantonRuns failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public Map<Integer, List<Run>> getCantonRuns() {
        return cantonRuns;
    }

    public Map<Integer, Rect> getCantonBounds() {
        return cantonBounds;
    }

    public void fillCantonOnArray(Integer cantonId, int argb, int[] pixels, int imageWidth, boolean onlyNonTransparent) {
        if (cantonId == null || cantonId <= 0) return;
        List<Run> runs = cantonRuns.get(cantonId);
        if (runs == null || runs.isEmpty()) return;

        for (Run r : runs) {
            int idx = r.y * imageWidth + r.x0;
            int end = r.y * imageWidth + r.x1;
            for (int i = idx; i <= end; i++) {
                if (!onlyNonTransparent || pixels[i] != 0x00000000) {
                    pixels[i] = argb;
                }
            }
        }
    }

    public void setCantonOnArray(Integer cantonId, int argb, int[] pixels, int imageWidth) {
        if (cantonId == null || cantonId <= 0) return;
        List<Run> runs = cantonRuns.get(cantonId);
        if (runs == null || runs.isEmpty()) return;

        for (Run r : runs) {
            int idx = r.y * imageWidth + r.x0;
            int end = r.y * imageWidth + r.x1;
            for (int i = idx; i <= end; i++) {
                pixels[i] = argb;
            }
        }
    }

    public void uploadRectForCanton(
            int textureId,
            BufferedImage image,
            int cantonId,
            MapPanelTextureSupport textures
    ) {
        Rect b = cantonBounds.get(cantonId);
        if (b == null || !b.valid()) return;

        textures.updateTextureRectFast(
                textureId,
                image,
                b.minX, b.minY,
                b.w(), b.h()
        );
    }

    public void rebuildSelectionOverlay(
            Set<Integer> selectedCantons,
            int[] selectionPix,
            int imageWidth,
            int argb
    ) {
        Arrays.fill(selectionPix, 0x00000000);

        if (selectedCantons == null || selectedCantons.isEmpty()) return;

        for (Integer cantonId : selectedCantons) {
            if (cantonId == null || cantonId <= 0) continue;
            setCantonOnArray(cantonId, argb, selectionPix, imageWidth);
        }
    }
}