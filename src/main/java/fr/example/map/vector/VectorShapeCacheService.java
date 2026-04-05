// file: src/main/java/fr/example/map/vector/VectorShapeCacheService.java
package fr.example.map.vector;

import fr.example.map.State;

import java.io.File;
import java.util.Map;

public final class VectorShapeCacheService {

    private static final String CANTON_BMP =
            "resources_ldn/map/cantons/cantons.bmp";

    private static final String CANTON_CSV =
            "resources_ldn/map/cantons/cantons.csv";

    private static final String CACHE_FILE =
            "resources_ldn/cache/vector_shapes.cache";

    private VectorShapeCacheService() {}

    public static VectorShapeRegistry tryLoad(
            Map<String, State> states,
            Map<Integer, Integer> rgbToCantonId
    ) {
        try {
            File cacheFile = new File(CACHE_FILE);
            if (!cacheFile.exists()) {
                System.out.println("[VECTOR][CACHE] miss (no cache file)");
                return null;
            }

            VectorCacheKey expected = buildKey(states, rgbToCantonId);
            VectorShapeCacheIO.CacheReadResult read = VectorShapeCacheIO.read(cacheFile);

            if (!expected.equals(read.key())) {
                System.out.println("[VECTOR][CACHE] miss (key mismatch)");
                return null;
            }

            VectorShapeRegistry reg = read.registry();
            if (reg == null) {
                System.out.println("[VECTOR][CACHE] miss (null registry)");
                return null;
            }

            return reg;

        } catch (Throwable t) {
            System.err.println("[VECTOR][CACHE] read error: " + t.getMessage());
            return null;
        }
    }

    public static void save(
            VectorShapeRegistry registry,
            Map<String, State> states,
            Map<Integer, Integer> rgbToCantonId
    ) {
        if (registry == null) return;

        try {
            File cacheFile = new File(CACHE_FILE);
            VectorCacheKey key = buildKey(states, rgbToCantonId);

            VectorShapeCacheIO.write(cacheFile, key, registry);

            System.out.println("[VECTOR][CACHE] saved"
                    + " | file=" + cacheFile.getPath()
                    + " | cantonShapes=" + registry.getCantonShapes().size()
                    + " | stateShapes=" + registry.getAllStateShapes().size());

        } catch (Throwable t) {
            System.err.println("[VECTOR][CACHE] save error: " + t.getMessage());
        }
    }

    private static VectorCacheKey buildKey(
            Map<String, State> states,
            Map<Integer, Integer> rgbToCantonId
    ) {
        File bmp = new File(CANTON_BMP);
        File csv = new File(CANTON_CSV);

        long bmpTs = bmp.exists() ? bmp.lastModified() : -1L;
        long bmpLen = bmp.exists() ? bmp.length() : -1L;

        long csvTs = csv.exists() ? csv.lastModified() : -1L;
        long csvLen = csv.exists() ? csv.length() : -1L;

        int rgbHash = VectorCacheKey.computeRgbMapHash(rgbToCantonId);
        int statesHash = VectorCacheKey.computeStatesHash(states);

        return new VectorCacheKey(
                bmpTs,
                bmpLen,
                csvTs,
                csvLen,
                rgbHash,
                statesHash
        );
    }
}