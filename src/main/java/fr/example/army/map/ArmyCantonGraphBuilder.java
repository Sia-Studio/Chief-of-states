package fr.example.army.map;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class ArmyCantonGraphBuilder {

    public static Map<Integer, ArmyCanton> build(
            BufferedImage image,
            Map<Integer, Integer> rgbToCantonId
    ) {
        Map<Integer, ArmyCanton> cantons = new HashMap<>();

        int w = image.getWidth();
        int h = image.getHeight();

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {

                int rgb = image.getRGB(x, y) & 0xFFFFFF;
                Integer id = rgbToCantonId.get(rgb);
                if (id == null) continue;

                cantons.putIfAbsent(id, new ArmyCanton(id));

                // droite & bas suffisent
                checkNeighbor(image, x, y, x + 1, y, rgb, id, rgbToCantonId, cantons);
                checkNeighbor(image, x, y, x, y + 1, rgb, id, rgbToCantonId, cantons);
            }
        }
        return cantons;
    }

    private static void checkNeighbor(
            BufferedImage image,
            int x1, int y1,
            int x2, int y2,
            int rgb,
            int id,
            Map<Integer, Integer> rgbToCantonId,
            Map<Integer, ArmyCanton> cantons
    ) {
        if (x2 >= image.getWidth() || y2 >= image.getHeight()) return;

        int rgb2 = image.getRGB(x2, y2) & 0xFFFFFF;
        if (rgb == rgb2) return;

        Integer id2 = rgbToCantonId.get(rgb2);
        if (id2 == null) return;

        cantons.putIfAbsent(id2, new ArmyCanton(id2));

        cantons.get(id).addNeighbor(id2);
        cantons.get(id2).addNeighbor(id);
    }
}
