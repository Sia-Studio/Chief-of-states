package fr.example.map;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

public class CantonCenterCalculator {

    public static Map<Integer, float[]> computeCenters(
            BufferedImage image,
            Map<Integer, Integer> rgbToCantonId
    ) {
        Map<Integer, long[]> acc = new HashMap<>();
        Map<Integer, Integer> count = new HashMap<>();

        int w = image.getWidth();
        int h = image.getHeight();

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {

                int rgb = image.getRGB(x, y) & 0xFFFFFF;
                Integer id = rgbToCantonId.get(rgb);
                if (id == null) continue;

                acc.computeIfAbsent(id, k -> new long[2]);
                acc.get(id)[0] += x;
                acc.get(id)[1] += y;
                count.put(id, count.getOrDefault(id, 0) + 1);
            }
        }

        Map<Integer, float[]> centers = new HashMap<>();
        for (int id : acc.keySet()) {
            long[] s = acc.get(id);
            int c = count.get(id);
            centers.put(id, new float[]{
                    s[0] / (float) c,
                    s[1] / (float) c
            });
        }

        return centers;
    }
}
