package fr.example.map.cantons;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.CRC32;

/**
 * CantonBorderCacheBuilder — génère cantons_border_cache.bin à partir de cantons.bmp + cantons.csv
 *
 * IMPORTANT: logique réutilisable par le runtime (pas un tool standalone).
 */
public final class CantonBorderCacheBuilder {

    private CantonBorderCacheBuilder() {}

    // Format header
    public static final int MAGIC = 0x43434E54; // "CCNT"
    public static final int VERSION = 1;

    private static final class RectAcc {
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
        void add(int x, int y) {
            if (x < minX) minX = x;
            if (y < minY) minY = y;
            if (x > maxX) maxX = x;
            if (y > maxY) maxY = y;
        }
        boolean valid() { return minX <= maxX && minY <= maxY; }
    }

    public static void buildAndWriteCache(
            Path cantonBmp,
            Path cantonsCsv,
            Path outFile
    ) throws Exception {

        if (!Files.exists(cantonBmp)) throw new FileNotFoundException("Missing BMP: " + cantonBmp);
        if (!Files.exists(cantonsCsv)) throw new FileNotFoundException("Missing CSV: " + cantonsCsv);

        Map<Integer, Integer> rgbToCanton = loadRgbToCanton(cantonsCsv);
        if (rgbToCanton.isEmpty()) throw new IllegalStateException("rgbToCanton empty (csv parse failed?)");

        byte[] bmpBytes = Files.readAllBytes(cantonBmp);
        long crc32 = crc32(bmpBytes);

        BufferedImage img = ImageIO.read(cantonBmp.toFile());
        int w = img.getWidth();
        int h = img.getHeight();

        // cantonId per pixel
        int[] cid = new int[w * h];
        Arrays.fill(cid, -1);

        Map<Integer, RectAcc> boundsAcc = new HashMap<>();

        for (int y = 0; y < h; y++) {
            int row = y * w;
            for (int x = 0; x < w; x++) {
                int rgb = img.getRGB(x, y) & 0xFFFFFF;
                Integer c = rgbToCanton.get(rgb);
                int id = (c == null) ? -1 : c;
                cid[row + x] = id;

                if (id > 0) {
                    RectAcc ra = boundsAcc.computeIfAbsent(id, k -> new RectAcc());
                    ra.add(x, y);
                }
            }
        }

        Map<Integer, List<CantonBorderCache.Run>> fillRuns = new HashMap<>();
        Map<Integer, List<CantonBorderCache.Run>> borderRuns = new HashMap<>();
        Map<Integer, Set<Integer>> neighbors = new HashMap<>();

        // Fill runs (RLE)
        for (int y = 0; y < h; y++) {
            int row = y * w;

            int runId = -1;
            int runStart = -1;

            for (int x = 0; x < w; x++) {
                int id = cid[row + x];

                if (id != runId) {
                    if (runId > 0 && runStart != -1) {
                        fillRuns.computeIfAbsent(runId, k -> new ArrayList<>())
                                .add(new CantonBorderCache.Run(y, runStart, x - 1));
                    }
                    runId = id;
                    runStart = (id > 0) ? x : -1;
                }
            }

            if (runId > 0 && runStart != -1) {
                fillRuns.computeIfAbsent(runId, k -> new ArrayList<>())
                        .add(new CantonBorderCache.Run(y, runStart, w - 1));
            }
        }

        // Border mask + neighbors (4-voisins)
        boolean[] borderMask = new boolean[w * h];

        for (int y = 0; y < h; y++) {
            int row = y * w;
            for (int x = 0; x < w; x++) {
                int id = cid[row + x];
                if (id <= 0) continue;

                int n = (y > 0)     ? cid[(y - 1) * w + x] : -1;
                int s = (y < h - 1) ? cid[(y + 1) * w + x] : -1;
                int e = (x < w - 1) ? cid[row + (x + 1)]   : -1;
                int w2= (x > 0)    ? cid[row + (x - 1)]   : -1;

                boolean border = (n != id || s != id || e != id || w2 != id);
                borderMask[row + x] = border;

                // voisins
                if (n > 0 && n != id) addNeighbor(neighbors, id, n);
                if (s > 0 && s != id) addNeighbor(neighbors, id, s);
                if (e > 0 && e != id) addNeighbor(neighbors, id, e);
                if (w2> 0 && w2!= id) addNeighbor(neighbors, id, w2);
            }
        }

        // Border runs (RLE sur borderMask)
        for (int y = 0; y < h; y++) {
            int row = y * w;

            int runId = -1;
            int runStart = -1;

            for (int x = 0; x < w; x++) {
                int id = cid[row + x];
                boolean border = (id > 0) && borderMask[row + x];
                int effective = border ? id : -1;

                if (effective != runId) {
                    if (runId > 0 && runStart != -1) {
                        borderRuns.computeIfAbsent(runId, k -> new ArrayList<>())
                                .add(new CantonBorderCache.Run(y, runStart, x - 1));
                    }
                    runId = effective;
                    runStart = (effective > 0) ? x : -1;
                }
            }

            if (runId > 0 && runStart != -1) {
                borderRuns.computeIfAbsent(runId, k -> new ArrayList<>())
                        .add(new CantonBorderCache.Run(y, runStart, w - 1));
            }
        }

        Map<Integer, CantonBorderCache.Rect> bounds = new HashMap<>();
        for (var e : boundsAcc.entrySet()) {
            RectAcc ra = e.getValue();
            if (ra != null && ra.valid()) {
                bounds.put(e.getKey(), new CantonBorderCache.Rect(ra.minX, ra.minY, ra.maxX, ra.maxY));
            }
        }

        // write cache
        Files.createDirectories(outFile.getParent());
        writeCache(outFile, w, h, crc32, bounds, fillRuns, borderRuns, neighbors);

        System.out.println("[CANTON][CACHE] built OK -> " + outFile.toAbsolutePath()
                + " cantons=" + bounds.size()
                + " bmp=" + w + "x" + h
                + " crc32=" + Long.toHexString(crc32));
    }

    // =================================================
    // IO: write
    // =================================================
    private static void writeCache(
            Path out,
            int w,
            int h,
            long crc32,
            Map<Integer, CantonBorderCache.Rect> bounds,
            Map<Integer, List<CantonBorderCache.Run>> fillRuns,
            Map<Integer, List<CantonBorderCache.Run>> borderRuns,
            Map<Integer, Set<Integer>> neighbors
    ) throws IOException {

        List<Integer> ids = new ArrayList<>(bounds.keySet());
        Collections.sort(ids);

        try (DataOutputStream dos = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(out)))) {

            dos.writeInt(MAGIC);
            dos.writeInt(VERSION);
            dos.writeInt(w);
            dos.writeInt(h);
            dos.writeLong(crc32);
            dos.writeInt(ids.size());

            for (int id : ids) {
                CantonBorderCache.Rect b = bounds.get(id);
                if (b == null || !b.valid()) continue;

                dos.writeInt(id);
                dos.writeInt(b.minX);
                dos.writeInt(b.minY);
                dos.writeInt(b.maxX);
                dos.writeInt(b.maxY);

                List<CantonBorderCache.Run> fr = fillRuns.get(id);
                if (fr == null) fr = Collections.emptyList();
                dos.writeInt(fr.size());
                for (CantonBorderCache.Run r : fr) {
                    dos.writeInt(r.y);
                    dos.writeInt(r.x0);
                    dos.writeInt(r.x1);
                }

                List<CantonBorderCache.Run> br = borderRuns.get(id);
                if (br == null) br = Collections.emptyList();
                dos.writeInt(br.size());
                for (CantonBorderCache.Run r : br) {
                    dos.writeInt(r.y);
                    dos.writeInt(r.x0);
                    dos.writeInt(r.x1);
                }

                Set<Integer> nb = neighbors.get(id);
                if (nb == null) nb = Collections.emptySet();
                List<Integer> nbl = new ArrayList<>(nb);
                Collections.sort(nbl);
                dos.writeInt(nbl.size());
                for (int v : nbl) dos.writeInt(v);
            }
        }
    }

    // =================================================
    // CSV parse: rgb->canton
    // =================================================
    private static Map<Integer, Integer> loadRgbToCanton(Path csv) throws IOException {
        Map<Integer, Integer> out = new HashMap<>();

        List<String> lines = Files.readAllLines(csv, StandardCharsets.UTF_8);
        for (String line : lines) {
            if (line == null) continue;
            String t = line.trim();
            if (t.isEmpty() || t.startsWith("#") || t.startsWith("//")) continue;

            String low = t.toLowerCase(Locale.ROOT);
            if (low.startsWith("id") || low.startsWith("id_du_canton")) continue;

            String[] p = t.split(";");
            if (p.length < 4) continue;

            Integer id = parseIntSafe(p[0]);
            Integer r  = parseIntSafe(p[1]);
            Integer g  = parseIntSafe(p[2]);
            Integer b  = parseIntSafe(p[3]);
            if (id == null || r == null || g == null || b == null) continue;
            if (id <= 0) continue;

            int rgb = ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
            out.put(rgb, id);
        }

        return out;
    }

    private static Integer parseIntSafe(String s) {
        try {
            if (s == null) return null;
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private static long crc32(byte[] data) {
        CRC32 c = new CRC32();
        c.update(data);
        return c.getValue();
    }

    private static void addNeighbor(Map<Integer, Set<Integer>> neighbors, int a, int b) {
        neighbors.computeIfAbsent(a, k -> new HashSet<>()).add(b);
        neighbors.computeIfAbsent(b, k -> new HashSet<>()).add(a);
    }
}
