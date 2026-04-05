// file: src/main/java/fr/example/map/mappanelgroup/MapPanelLinksSupport.java
package fr.example.map.mappanelgroup;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.example.map.State;
import fr.example.map.StateMapRenderer;
import fr.example.map.cantons.CantonType;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

public final class MapPanelLinksSupport {

    private static final ObjectMapper JSON = new ObjectMapper();

    public static final int COLOR_HIGHWAY = 0xFF8C8C8C;
    public static final int COLOR_RAILWAY = 0xFF8C5226;
    public static final int COLOR_SUBWAY = 0xFFCCC5B5;

    public static final byte BIT_HIGHWAY = 1;
    public static final byte BIT_RAILWAY = 2;
    public static final byte BIT_SUBWAY = 4;

    public static final int OVERLAP_PENALTY = 60;

    private final String cantonBmpPath;
    private final String cantonsCsvA;
    private final String cantonsCsvB;
    private final StateMapRenderer renderer;
    private final Map<Integer, Integer> rgbToCantonId;

    private Map<Integer, CantonType> cantonTypes = new HashMap<>();
    private Map<Integer, int[]> cantonCenters = new HashMap<>();
    private boolean[][] walkable;

    public MapPanelLinksSupport(
            String cantonBmpPath,
            String cantonsCsvA,
            String cantonsCsvB,
            StateMapRenderer renderer,
            Map<Integer, Integer> rgbToCantonId
    ) {
        this.cantonBmpPath = cantonBmpPath;
        this.cantonsCsvA = cantonsCsvA;
        this.cantonsCsvB = cantonsCsvB;
        this.renderer = renderer;
        this.rgbToCantonId = rgbToCantonId;
    }

    public void initialize() {
        this.cantonTypes = loadCantonTypesFromCsv();
        this.cantonCenters = computeCantonCenters();
        this.walkable = buildWalkableMask();
    }

    public Map<Integer, CantonType> getCantonTypes() {
        return cantonTypes;
    }

    public Map<Integer, int[]> getCantonCenters() {
        return cantonCenters;
    }

    public boolean[][] getWalkable() {
        return walkable;
    }

    public List<List<Integer>> loadPathsOnlySafeFiltered(String path) {
        File f = new File(path);
        if (!f.exists()) {
            System.out.println("[CANTON][LINKS] Missing: " + path);
            return Collections.emptyList();
        }

        try {
            JsonNode root = JSON.readTree(f);
            if (root == null || root.isNull()) return Collections.emptyList();

            JsonNode paths = root.get("paths");
            if (paths == null || !paths.isArray()) {
                System.err.println("[CANTON][LINKS] Invalid file (missing paths[]): " + path);
                return Collections.emptyList();
            }

            List<List<Integer>> out = new ArrayList<>();

            for (JsonNode arr : paths) {
                if (arr == null || !arr.isArray() || arr.size() < 2) continue;

                List<Integer> p = new ArrayList<>(arr.size());
                for (JsonNode n : arr) {
                    if (n == null) continue;
                    int v = n.asInt(-1);
                    if (v > 0) p.add(v);
                }

                if (p.size() >= 2) out.add(p);
            }

            filterOceanCantonsInPaths(out);

            System.out.println("[CANTON][LINKS] " + path + " paths=" + out.size());
            return out;

        } catch (Exception e) {
            System.err.println("[CANTON][LINKS] Failed load: " + path);
            e.printStackTrace();
            return Collections.emptyList();
        }
    }

    /**
     * ✅ Nouveau :
     * Renvoie des polylines monde (coords carte) pour rendu vectoriel des highways.
     */
    public List<List<int[]>> buildHighwayPolylines(List<List<Integer>> highwayPaths) {
        return buildNetworkPolylines(highwayPaths, 0, "HIGHWAY");
    }

    /**
     * ✅ Rendu raster legacy conservé pour railway / subway.
     */
    public BufferedImage buildLinksOverlay(
            List<List<Integer>> highwayPaths,
            List<List<Integer>> railwayPaths,
            List<List<Integer>> subwayPaths
    ) {
        int w = renderer.getMapWidth();
        int h = renderer.getMapHeight();

        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        if (cantonCenters.isEmpty()) return img;

        byte[][] occ = new byte[h][w];

        drawNetworkPathsRaster(
                img, occ,
                highwayPaths,
                COLOR_HIGHWAY,
                "HIGHWAY",
                BIT_HIGHWAY,
                0
        );

        drawNetworkPathsRaster(
                img, occ,
                railwayPaths,
                COLOR_RAILWAY,
                "RAILWAY",
                BIT_RAILWAY,
                +2
        );

        drawNetworkPathsRaster(
                img, occ,
                subwayPaths,
                COLOR_SUBWAY,
                "SUBWAY",
                BIT_SUBWAY,
                -2
        );

        System.out.println("[CANTON][LINKS] overlay built");
        return img;
    }

    private List<List<int[]>> buildNetworkPolylines(
            List<List<Integer>> paths,
            int laneOffsetPx,
            String tag
    ) {
        List<List<int[]>> out = new ArrayList<>();
        if (paths == null || paths.isEmpty()) {
            System.out.println("[CANTON][LINKS][" + tag + "][VEC] no paths");
            return out;
        }

        int totalSegments = 0;
        int builtPolylines = 0;

        for (List<Integer> path : paths) {
            if (path == null || path.size() < 2) continue;

            List<int[]> joined = new ArrayList<>();

            for (int i = 0; i < path.size() - 1; i++) {
                Integer ca = path.get(i);
                Integer cb = path.get(i + 1);
                if (ca == null || cb == null || Objects.equals(ca, cb)) continue;

                int[] A = cantonCenters.get(ca);
                int[] B = cantonCenters.get(cb);
                if (A == null || B == null) continue;

                totalSegments++;

                int ax = A[0], ay = A[1];
                int bx = B[0], by = B[1];

                float dx = bx - ax;
                float dy = by - ay;
                float len = (float) Math.sqrt(dx * dx + dy * dy);
                if (len < 1f) continue;

                float px = -dy / len;
                float py = dx / len;

                int prefAx = Math.round(ax + px * laneOffsetPx);
                int prefAy = Math.round(ay + py * laneOffsetPx);
                int prefBx = Math.round(bx + px * laneOffsetPx);
                int prefBy = Math.round(by + py * laneOffsetPx);

                int[] SA = snapToCantonPixel(prefAx, prefAy, ca, 64);
                int[] SB = snapToCantonPixel(prefBx, prefBy, cb, 64);
                if (SA == null || SB == null) continue;

                List<int[]> segment = computePathPixelsWithinCantonPairSeparated(
                        SA[0], SA[1],
                        SB[0], SB[1],
                        ca, cb,
                        null,
                        (byte) 0
                );

                if (segment == null || segment.size() < 2) continue;

                if (joined.isEmpty()) {
                    joined.addAll(segment);
                } else {
                    for (int k = 1; k < segment.size(); k++) {
                        joined.add(segment.get(k));
                    }
                }
            }

            if (joined.size() >= 2) {
                List<int[]> simplified = simplifyPolyline(joined);
                if (simplified.size() >= 2) {
                    out.add(simplified);
                    builtPolylines++;
                }
            }
        }

        System.out.println("[CANTON][LINKS][" + tag + "][VEC] segments=" + totalSegments + " polylines=" + builtPolylines);
        return out;
    }

    private void drawNetworkPathsRaster(
            BufferedImage img,
            byte[][] occ,
            List<List<Integer>> paths,
            int argb,
            String tag,
            byte netBit,
            int laneOffsetPx
    ) {
        if (paths == null || paths.isEmpty()) {
            System.out.println("[CANTON][LINKS][" + tag + "] no paths");
            return;
        }

        int segments = 0;
        int drawnSegments = 0;

        for (List<Integer> path : paths) {
            if (path == null || path.size() < 2) continue;

            for (int i = 0; i < path.size() - 1; i++) {
                Integer ca = path.get(i);
                Integer cb = path.get(i + 1);
                if (ca == null || cb == null) continue;
                if (Objects.equals(ca, cb)) continue;

                int[] A = cantonCenters.get(ca);
                int[] B = cantonCenters.get(cb);
                if (A == null || B == null) continue;

                segments++;

                int ax = A[0], ay = A[1];
                int bx = B[0], by = B[1];

                float dx = bx - ax;
                float dy = by - ay;
                float len = (float) Math.sqrt(dx * dx + dy * dy);
                if (len < 1f) continue;

                float px = -dy / len;
                float py = dx / len;

                int prefAx = Math.round(ax + px * laneOffsetPx);
                int prefAy = Math.round(ay + py * laneOffsetPx);
                int prefBx = Math.round(bx + px * laneOffsetPx);
                int prefBy = Math.round(by + py * laneOffsetPx);

                int[] SA = snapToCantonPixel(prefAx, prefAy, ca, 64);
                int[] SB = snapToCantonPixel(prefBx, prefBy, cb, 64);
                if (SA == null || SB == null) continue;

                List<int[]> segment = computePathPixelsWithinCantonPairSeparated(
                        SA[0], SA[1],
                        SB[0], SB[1],
                        ca, cb,
                        occ,
                        netBit
                );

                if (segment == null || segment.isEmpty()) continue;

                for (int[] p : segment) {
                    int wx = p[0];
                    int wy = p[1];
                    img.setRGB(wx, wy, argb);
                    if (occ != null) {
                        occ[wy][wx] |= netBit;
                    }
                }

                drawnSegments++;
            }
        }

        System.out.println("[CANTON][LINKS][" + tag + "] segments=" + segments + " drawn=" + drawnSegments);
    }

    private int[] snapToCantonPixel(int x, int y, int cantonId, int maxRadius) {
        int w = renderer.getMapWidth();
        int h = renderer.getMapHeight();

        x = Math.max(0, Math.min(w - 1, x));
        y = Math.max(0, Math.min(h - 1, y));

        Integer c0 = renderer.getCantonAtPixel(x, y);
        if (c0 != null && c0 == cantonId && walkable[y][x]) {
            return new int[]{x, y};
        }

        for (int r = 1; r <= maxRadius; r++) {
            int minX = Math.max(0, x - r);
            int maxX = Math.min(w - 1, x + r);
            int minY = Math.max(0, y - r);
            int maxY = Math.min(h - 1, y + r);

            for (int xx = minX; xx <= maxX; xx++) {
                int yy1 = minY;
                if (walkable[yy1][xx]) {
                    Integer c = renderer.getCantonAtPixel(xx, yy1);
                    if (c != null && c == cantonId) return new int[]{xx, yy1};
                }
                int yy2 = maxY;
                if (yy2 != yy1 && walkable[yy2][xx]) {
                    Integer c = renderer.getCantonAtPixel(xx, yy2);
                    if (c != null && c == cantonId) return new int[]{xx, yy2};
                }
            }

            for (int yy = minY; yy <= maxY; yy++) {
                int xx1 = minX;
                if (walkable[yy][xx1]) {
                    Integer c = renderer.getCantonAtPixel(xx1, yy);
                    if (c != null && c == cantonId) return new int[]{xx1, yy};
                }
                int xx2 = maxX;
                if (walkable[yy][xx2]) {
                    Integer c = renderer.getCantonAtPixel(xx2, yy);
                    if (c != null && c == cantonId) return new int[]{xx2, yy};
                }
            }
        }

        return null;
    }

    /**
     * ✅ Ex-A* de rendu, maintenant séparé pour pouvoir renvoyer une polyline.
     */
    private List<int[]> computePathPixelsWithinCantonPairSeparated(
            int x0, int y0,
            int x1, int y1,
            int ca,
            int cb,
            byte[][] occ,
            byte netBit
    ) {
        if (walkable == null) return null;

        int w = renderer.getMapWidth();
        int h = renderer.getMapHeight();

        x0 = Math.max(0, Math.min(w - 1, x0));
        y0 = Math.max(0, Math.min(h - 1, y0));
        x1 = Math.max(0, Math.min(w - 1, x1));
        y1 = Math.max(0, Math.min(h - 1, y1));

        if (!walkable[y0][x0] || !walkable[y1][x1]) return null;

        Integer cStart = renderer.getCantonAtPixel(x0, y0);
        Integer cEnd = renderer.getCantonAtPixel(x1, y1);
        if (cStart == null || cEnd == null) return null;
        if (!(cStart == ca || cStart == cb)) return null;
        if (!(cEnd == ca || cEnd == cb)) return null;

        int pad = 96;
        int minX = Math.max(0, Math.min(x0, x1) - pad);
        int maxX = Math.min(w - 1, Math.max(x0, x1) + pad);
        int minY = Math.max(0, Math.min(y0, y1) - pad);
        int maxY = Math.min(h - 1, Math.max(y0, y1) + pad);

        int bw = maxX - minX + 1;
        int bh = maxY - minY + 1;

        int sx = x0 - minX;
        int sy = y0 - minY;
        int tx = x1 - minX;
        int ty = y1 - minY;

        int size = bw * bh;
        int INF = 1_000_000_000;

        int[] g = new int[size];
        int[] prev = new int[size];
        Arrays.fill(g, INF);
        Arrays.fill(prev, -1);

        int[] cantonCache = new int[size];
        Arrays.fill(cantonCache, -2);

        PriorityQueue<Node> pq = new PriorityQueue<>(Comparator.comparingInt(n -> n.f));

        int sIdx = sy * bw + sx;
        g[sIdx] = 0;
        pq.add(new Node(sx, sy, hManhattan(sx, sy, tx, ty)));

        int[] DX = {1, -1, 0, 0};
        int[] DY = {0, 0, 1, -1};

        int found = -1;

        while (!pq.isEmpty()) {
            Node cur = pq.poll();
            int cx = cur.x;
            int cy = cur.y;
            int cIdx = cy * bw + cx;

            if (cx == tx && cy == ty) {
                found = cIdx;
                break;
            }

            int base = g[cIdx];
            if (base == INF) continue;

            for (int k = 0; k < 4; k++) {
                int nx = cx + DX[k];
                int ny = cy + DY[k];
                if (nx < 0 || ny < 0 || nx >= bw || ny >= bh) continue;

                int wx = nx + minX;
                int wy = ny + minY;
                if (!walkable[wy][wx]) continue;

                int nIdx = ny * bw + nx;

                int cc = cantonCache[nIdx];
                if (cc == -2) {
                    Integer c = renderer.getCantonAtPixel(wx, wy);
                    cc = (c == null) ? -1 : c;
                    cantonCache[nIdx] = cc;
                }
                if (!(cc == ca || cc == cb)) continue;

                int penalty = 0;
                if (occ != null) {
                    byte o = occ[wy][wx];
                    if (o != 0 && (o & netBit) == 0) {
                        penalty = OVERLAP_PENALTY;
                    }
                }

                int ng = base + 1 + penalty;

                if (ng < g[nIdx]) {
                    g[nIdx] = ng;
                    prev[nIdx] = cIdx;
                    int f = ng + hManhattan(nx, ny, tx, ty);
                    pq.add(new Node(nx, ny, f));
                }
            }
        }

        if (found < 0) return null;

        List<int[]> pathPixels = new ArrayList<>();
        int idx = found;
        while (idx != -1) {
            int cx = idx % bw;
            int cy = idx / bw;
            int wx = cx + minX;
            int wy = cy + minY;
            pathPixels.add(new int[]{wx, wy});
            idx = prev[idx];
        }

        Collections.reverse(pathPixels);
        return pathPixels;
    }

    private List<int[]> simplifyPolyline(List<int[]> src) {
        if (src == null || src.size() < 3) return (src == null) ? Collections.emptyList() : src;

        List<int[]> out = new ArrayList<>();
        out.add(copyPoint(src.get(0)));

        for (int i = 1; i < src.size() - 1; i++) {
            int[] a = src.get(i - 1);
            int[] b = src.get(i);
            int[] c = src.get(i + 1);

            int dx1 = Integer.compare(b[0] - a[0], 0);
            int dy1 = Integer.compare(b[1] - a[1], 0);
            int dx2 = Integer.compare(c[0] - b[0], 0);
            int dy2 = Integer.compare(c[1] - b[1], 0);

            boolean collinear = (dx1 == dx2 && dy1 == dy2);
            if (!collinear) {
                out.add(copyPoint(b));
            }
        }

        out.add(copyPoint(src.get(src.size() - 1)));

        if (out.size() < 2) {
            return src;
        }
        return out;
    }

    private int[] copyPoint(int[] p) {
        return new int[]{p[0], p[1]};
    }

    private int hManhattan(int x0, int y0, int x1, int y1) {
        return Math.abs(x1 - x0) + Math.abs(y1 - y0);
    }

    private static final class Node {
        final int x;
        final int y;
        final int f;

        Node(int x, int y, int f) {
            this.x = x;
            this.y = y;
            this.f = f;
        }
    }

    private boolean[][] buildWalkableMask() {
        int w = renderer.getMapWidth();
        int h = renderer.getMapHeight();

        boolean[][] m = new boolean[h][w];

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                State s = renderer.getStateAtPixel(x, y);
                if (s != null && s.isOcean()) {
                    m[y][x] = false;
                    continue;
                }

                Integer canton = renderer.getCantonAtPixel(x, y);
                if (canton != null && cantonTypes != null && !cantonTypes.isEmpty()) {
                    CantonType t = cantonTypes.get(canton);
                    if (t != null && t.isOcean()) {
                        m[y][x] = false;
                        continue;
                    }
                }

                m[y][x] = true;
            }
        }

        System.out.println("[CANTON][LINKS] walkable mask built " + w + "x" + h);
        return m;
    }

    private Map<Integer, int[]> computeCantonCenters() {
        Map<Integer, long[]> acc = new HashMap<>();

        try {
            BufferedImage img = ImageIO.read(new File(cantonBmpPath));
            int w = img.getWidth();
            int h = img.getHeight();

            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int rgb = img.getRGB(x, y) & 0xFFFFFF;
                    Integer cantonId = rgbToCantonId.get(rgb);
                    if (cantonId == null) continue;

                    long[] a = acc.computeIfAbsent(cantonId, k -> new long[3]);
                    a[0] += x;
                    a[1] += y;
                    a[2] += 1;
                }
            }
        } catch (Exception e) {
            System.err.println("[CANTON][CENTERS] Failed: " + e.getMessage());
            e.printStackTrace();
        }

        Map<Integer, int[]> out = new HashMap<>();
        for (var e : acc.entrySet()) {
            long[] v = e.getValue();
            if (v[2] <= 0) continue;
            out.put(e.getKey(), new int[]{
                    (int) (v[0] / v[2]),
                    (int) (v[1] / v[2])
            });
        }

        System.out.println("[CANTON][CENTERS] computed=" + out.size());
        return out;
    }

    private void filterOceanCantonsInPaths(List<List<Integer>> paths) {
        if (paths == null || paths.isEmpty()) return;
        if (cantonTypes == null || cantonTypes.isEmpty()) return;

        for (List<Integer> p : paths) {
            if (p == null) continue;
            p.removeIf(id -> isOceanCanton(id, cantonTypes));
        }
        paths.removeIf(p -> p == null || p.size() < 2);
    }

    private boolean isOceanCanton(int id, Map<Integer, CantonType> types) {
        CantonType t = types.get(id);
        return t != null && t.isOcean();
    }

    private Map<Integer, CantonType> loadCantonTypesFromCsv() {
        Path pA = Paths.get(cantonsCsvA);
        Path pB = Paths.get(cantonsCsvB);
        Path p = java.nio.file.Files.exists(pA) ? pA : pB;

        Map<Integer, CantonType> out = new HashMap<>();

        if (p == null || !java.nio.file.Files.exists(p)) {
            System.err.println("[CANTON][TYPE] cantons.csv missing -> default LAND");
            return out;
        }

        try {
            List<String> lines = java.nio.file.Files.readAllLines(p, StandardCharsets.UTF_8);
            for (String line : lines) {
                if (line == null) continue;
                String t = line.trim();
                if (t.isEmpty() || t.startsWith("#") || t.startsWith("//")) continue;

                String low = t.toLowerCase(Locale.ROOT);
                if (low.startsWith("id_du_canton") || low.startsWith("id;") || low.startsWith("id_canton")) {
                    continue;
                }

                String[] parts = t.split(";");
                if (parts.length < 1) continue;

                Integer id = null;
                try {
                    id = Integer.parseInt(parts[0].trim());
                } catch (Exception ignored) {
                }

                if (id == null) continue;

                String typeStr = (parts.length >= 6) ? parts[5].trim() : "land";
                out.put(id, CantonType.fromString(typeStr));
            }
        } catch (Exception e) {
            System.err.println("[CANTON][TYPE] read csv failed: " + e.getMessage());
            e.printStackTrace();
        }

        System.out.println("[CANTON][TYPE] loaded=" + out.size());
        return out;
    }
}