package fr.example.map.cantons;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.CRC32;

/**
 * CantonBorderCacheService — COS WM
 *
 * RUNTIME RULE:
 * - Au démarrage, on appelle ensureCacheLoaded()
 * - Si le fichier cache n'existe pas ou ne match pas le BMP -> rebuild + load
 * - Ensuite MapPanel/Renderer récupèrent les runs/bounds depuis get()
 */
public final class CantonBorderCacheService {

    private CantonBorderCacheService() {}

    private static final Path BMP =
            Paths.get("resources_ldn", "map", "cantons", "cantons.bmp");

    private static final Path CSV_A =
            Paths.get("resources_ldn", "map", "cantons", "cantons.csv");

    private static final Path CSV_B =
            Paths.get("resources_ldn", "map", "cantons.csv");

    private static final Path CACHE =
            Paths.get("resources_ldn", "map", "cantons", "cantons_border_cache.bin");

    private static volatile CantonBorderCache LOADED = null;

    // =================================================
    // PUBLIC API
    // =================================================

    /** Appel unique conseillé au démarrage. Safe si appelé plusieurs fois. */
    public static void ensureCacheLoaded() {
        if (LOADED != null) return;

        synchronized (CantonBorderCacheService.class) {
            if (LOADED != null) return;

            try {
                LOADED = loadOrRebuild();
            } catch (Exception e) {
                System.err.println("[CANTON][CACHE] ensureCacheLoaded FAILED: " + e.getMessage());
                e.printStackTrace();
                LOADED = emptyFallback();
            }
        }
    }

    public static CantonBorderCache get() {
        ensureCacheLoaded();
        return LOADED;
    }

    /** Tool/Debug: rebuild même si le cache existe. */
    public static void forceRebuild() {
        synchronized (CantonBorderCacheService.class) {
            try {
                rebuildCacheFile();
                LOADED = readCacheFile(CACHE, currentBmpCrc32());
                System.out.println("[CANTON][CACHE] forceRebuild OK");
            } catch (Exception e) {
                System.err.println("[CANTON][CACHE] forceRebuild FAILED: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    // =================================================
    // INTERNAL
    // =================================================

    private static CantonBorderCache loadOrRebuild() throws Exception {

        if (!Files.exists(BMP)) {
            System.err.println("[CANTON][CACHE] Missing BMP: " + BMP.toAbsolutePath());
            return emptyFallback();
        }

        long crc = currentBmpCrc32();

        // cache absent => rebuild
        if (!Files.exists(CACHE)) {
            System.out.println("[CANTON][CACHE] Missing cache -> rebuild");
            rebuildCacheFile();
            return readCacheFile(CACHE, crc);
        }

        // cache présent -> tente lecture + validation CRC/size
        CantonBorderCache cached = tryReadCacheValidated(CACHE, crc);
        if (cached != null) {
            System.out.println("[CANTON][CACHE] cache OK (crc=" + Long.toHexString(crc) + ")");
            return cached;
        }

        // sinon rebuild
        System.out.println("[CANTON][CACHE] cache invalid/outdated -> rebuild");
        rebuildCacheFile();
        return readCacheFile(CACHE, crc);
    }

    private static void rebuildCacheFile() throws Exception {
        Path csv = Files.exists(CSV_A) ? CSV_A : CSV_B;
        if (!Files.exists(csv)) {
            throw new FileNotFoundException("[CANTON][CACHE] Missing CSV: " + csv.toAbsolutePath());
        }
        CantonBorderCacheBuilder.buildAndWriteCache(BMP, csv, CACHE);
    }

    private static CantonBorderCache tryReadCacheValidated(Path file, long expectedCrc) {
        try {
            CantonBorderCache c = readCacheFile(file, expectedCrc);
            if (c == null) return null;

            // validation basique: crc + dims non nulles
            if (c.getBmpCrc32() != expectedCrc) return null;
            if (c.getWidth() <= 0 || c.getHeight() <= 0) return null;

            return c;

        } catch (Exception e) {
            return null;
        }
    }

    private static CantonBorderCache readCacheFile(Path file, long expectedCrc) throws Exception {

        if (!Files.exists(file)) return null;

        try (DataInputStream dis = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {

            int magic = dis.readInt();
            int version = dis.readInt();
            if (magic != CantonBorderCacheBuilder.MAGIC) {
                System.err.println("[CANTON][CACHE] bad magic");
                return null;
            }
            if (version != CantonBorderCacheBuilder.VERSION) {
                System.err.println("[CANTON][CACHE] bad version=" + version);
                return null;
            }

            int w = dis.readInt();
            int h = dis.readInt();
            long crc = dis.readLong();
            int count = dis.readInt();

            if (crc != expectedCrc) {
                return null;
            }

            Map<Integer, CantonBorderCache.Rect> bounds = new HashMap<>();
            Map<Integer, List<CantonBorderCache.Run>> fillRuns = new HashMap<>();
            Map<Integer, List<CantonBorderCache.Run>> borderRuns = new HashMap<>();
            Map<Integer, Set<Integer>> neighbors = new HashMap<>();

            for (int i = 0; i < count; i++) {
                int id = dis.readInt();

                int minX = dis.readInt();
                int minY = dis.readInt();
                int maxX = dis.readInt();
                int maxY = dis.readInt();

                bounds.put(id, new CantonBorderCache.Rect(minX, minY, maxX, maxY));

                int fillN = dis.readInt();
                List<CantonBorderCache.Run> fr = new ArrayList<>(Math.max(0, fillN));
                for (int k = 0; k < fillN; k++) {
                    int y = dis.readInt();
                    int x0 = dis.readInt();
                    int x1 = dis.readInt();
                    fr.add(new CantonBorderCache.Run(y, x0, x1));
                }
                fillRuns.put(id, fr);

                int borderN = dis.readInt();
                List<CantonBorderCache.Run> br = new ArrayList<>(Math.max(0, borderN));
                for (int k = 0; k < borderN; k++) {
                    int y = dis.readInt();
                    int x0 = dis.readInt();
                    int x1 = dis.readInt();
                    br.add(new CantonBorderCache.Run(y, x0, x1));
                }
                borderRuns.put(id, br);

                int nbN = dis.readInt();
                Set<Integer> nb = new HashSet<>();
                for (int k = 0; k < nbN; k++) nb.add(dis.readInt());
                neighbors.put(id, nb);
            }

            return new CantonBorderCache(w, h, crc, bounds, fillRuns, borderRuns, neighbors);
        }
    }

    private static long currentBmpCrc32() throws Exception {
        byte[] bytes = Files.readAllBytes(BMP);
        CRC32 c = new CRC32();
        c.update(bytes);
        return c.getValue();
    }

    private static CantonBorderCache emptyFallback() {
        return new CantonBorderCache(
                0, 0, 0L,
                new HashMap<>(),
                new HashMap<>(),
                new HashMap<>(),
                new HashMap<>()
        );
    }
}
