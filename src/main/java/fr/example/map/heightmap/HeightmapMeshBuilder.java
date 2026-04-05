// file: src/main/java/fr/example/map/heightmap/HeightmapMeshBuilder.java
package fr.example.map.heightmap;

import fr.example.map.rivers.RiverDataMap;
import fr.example.map.rivers.RiverService;
import fr.example.relief.ReliefConfig;
import fr.example.relief.ReliefTerrainMesh;

import java.awt.image.BufferedImage;

/**
 * Génère le mesh 3D du relief à partir de la heightmap.
 *
 * Version :
 * - alignée avec le raster carte
 * - relief HOI4-like
 * - micro-rugosité légère
 * - ridge amplification pour mieux faire ressortir les chaînes
 * - creusement local des rivières/fleuves via RiverService
 */
public final class HeightmapMeshBuilder {

    private HeightmapMeshBuilder() {}

    public static ReliefTerrainMesh buildFromHeightmap(BufferedImage heightmap) {
        if (heightmap == null) return emptyMesh();

        int mapW = Math.max(1, heightmap.getWidth());
        int mapH = Math.max(1, heightmap.getHeight());

        int step = Math.max(1, ReliefConfig.MESH_STEP);

        int gridW = (mapW / step) + 1;
        int gridH = (mapH / step) + 1;

        int vertexCount = gridW * gridH;
        int quadCountX = Math.max(0, gridW - 1);
        int quadCountY = Math.max(0, gridH - 1);
        int quadCount = quadCountX * quadCountY;
        int indexCount = quadCount * 6;

        float[] vertices = new float[vertexCount * 3];
        float[] uvs = new float[vertexCount * 2];
        float[] normals = new float[vertexCount * 3];
        int[] indices = new int[indexCount];

        float[][] shaped = buildShapedHeightField(heightmap);

        buildVerticesAndUvs(
                shaped,
                step,
                mapW,
                mapH,
                gridW,
                gridH,
                vertices,
                uvs
        );

        buildIndices(gridW, gridH, indices);
        buildNormals(gridW, gridH, vertices, normals);

        return new ReliefTerrainMesh(
                vertices,
                uvs,
                normals,
                indices,
                mapW,
                mapH,
                gridW,
                gridH,
                step
        );
    }

    private static float[][] buildShapedHeightField(BufferedImage heightmap) {
        int w = Math.max(1, heightmap.getWidth());
        int h = Math.max(1, heightmap.getHeight());

        float[][] raw = new float[w][h];

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                raw[x][y] = HeightmapService.sampleNormalizedHeightNearest(heightmap, x, y);
            }
        }

        int smoothRadius = Math.max(0, ReliefConfig.HEIGHT_SMOOTH_RADIUS);
        float[][] smoothed = (smoothRadius > 0)
                ? smoothHeightField(raw, smoothRadius)
                : raw;

        RiverService.ensureLoaded();
        RiverDataMap rivers = RiverService.getScaledData(w, h);

        float[][] shaped = new float[w][h];

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                float land = smoothed[x][y];

                // ------------------------------------------------
                // Courbe principale HOI4-like
                // ------------------------------------------------
                land = shapeHeightHoi4Like(land);

                // ------------------------------------------------
                // Micro-relief : compare au voisinage immédiat
                // ------------------------------------------------
                float neighborAvg =
                        (getHeightSafe(smoothed, x - 1, y) +
                                getHeightSafe(smoothed, x + 1, y) +
                                getHeightSafe(smoothed, x, y - 1) +
                                getHeightSafe(smoothed, x, y + 1)) * 0.25f;

                float micro = land - neighborAvg;
                land += micro * 0.35f;

                // ------------------------------------------------
                // Ridge amplification :
                // accentue les crêtes et les cassures de pente
                // sans brutaliser les plaines
                // ------------------------------------------------
                float dx = getHeightSafe(smoothed, x + 1, y) - getHeightSafe(smoothed, x - 1, y);
                float dy = getHeightSafe(smoothed, x, y + 1) - getHeightSafe(smoothed, x, y - 1);
                float gradient = (float) Math.sqrt(dx * dx + dy * dy);

                float ridgeMask = smoothstep(invLerp(0.02f, 0.16f, gradient));
                float highMask = smoothstep(invLerp(0.45f, 1.0f, land));

                land += ridgeMask * highMask * 0.09f;

                // ------------------------------------------------
                // Rivers / Fleuves :
                // creusement local du relief pour influencer
                // les normales et la lisibilité des lits
                // ------------------------------------------------
                float riverPresence = rivers.getPresenceAt(x, y);
                float riverColor = rivers.getColorLevelAt(x, y);
                float riverDepth = rivers.getDepthLevelAt(x, y);

                if (riverPresence > 0.001f) {
                    float carve =
                            riverDepth
                                    * riverPresence
                                    * (0.025f + 0.070f * riverColor);

                    // creusement principal
                    land -= carve;

                    // assouplissement complémentaire des berges
                    land -= riverDepth * riverPresence * 0.014f;
                }

                shaped[x][y] = clampFloat(land, 0f, 1f);
            }
        }

        return shaped;
    }

    private static float[][] smoothHeightField(float[][] src, int radius) {
        int w = src.length;
        int h = src[0].length;

        float[][] dst = new float[w][h];

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                float total = 0f;
                float weightSum = 0f;

                for (int dy = -radius; dy <= radius; dy++) {
                    for (int dx = -radius; dx <= radius; dx++) {
                        int sx = clampInt(x + dx, 0, w - 1);
                        int sy = clampInt(y + dy, 0, h - 1);

                        float dist = (float) Math.sqrt(dx * dx + dy * dy);
                        float weight = 1f / (1f + dist);

                        total += src[sx][sy] * weight;
                        weightSum += weight;
                    }
                }

                dst[x][y] = (weightSum <= 0f) ? src[x][y] : (total / weightSum);
            }
        }

        return dst;
    }

    private static void buildVerticesAndUvs(
            float[][] shaped,
            int step,
            int mapW,
            int mapH,
            int gridW,
            int gridH,
            float[] vertices,
            float[] uvs
    ) {
        float hScale = ReliefConfig.HEIGHT_SCALE * ReliefConfig.RELIEF_EXAGGERATION;

        int v = 0;
        int t = 0;

        for (int gy = 0; gy < gridH; gy++) {
            float worldY = computeWorldEdgeCoord(gy, step, mapH);

            for (int gx = 0; gx < gridW; gx++) {
                float worldX = computeWorldEdgeCoord(gx, step, mapW);

                float sampleX = worldToSamplePixel(worldX, mapW);
                float sampleY = worldToSamplePixel(worldY, mapH);

                float h = sampleFieldBilinear(shaped, sampleX, sampleY);
                float z = h * hScale;

                vertices[v++] = worldX;
                vertices[v++] = worldY;
                vertices[v++] = z;

                float u = (mapW <= 0) ? 0f : (worldX / (float) mapW);
                float vv = (mapH <= 0) ? 0f : (worldY / (float) mapH);

                uvs[t++] = clampFloat(u, 0f, 1f);
                uvs[t++] = clampFloat(vv, 0f, 1f);
            }
        }
    }

    private static float computeWorldEdgeCoord(int gridIndex, int step, int mapSize) {
        int raw = gridIndex * step;
        if (raw >= mapSize) return mapSize;
        return raw;
    }

    private static float worldToSamplePixel(float worldCoord, int mapSize) {
        if (mapSize <= 1) return 0f;
        return clampFloat(worldCoord - 0.5f, 0f, mapSize - 1f);
    }

    private static float sampleFieldBilinear(float[][] field, float x, float y) {
        int w = field.length;
        int h = field[0].length;

        float cx = clampFloat(x, 0f, w - 1f);
        float cy = clampFloat(y, 0f, h - 1f);

        int x0 = (int) Math.floor(cx);
        int y0 = (int) Math.floor(cy);
        int x1 = Math.min(w - 1, x0 + 1);
        int y1 = Math.min(h - 1, y0 + 1);

        float tx = cx - x0;
        float ty = cy - y0;

        float h00 = field[x0][y0];
        float h10 = field[x1][y0];
        float h01 = field[x0][y1];
        float h11 = field[x1][y1];

        float hx0 = lerp(h00, h10, tx);
        float hx1 = lerp(h01, h11, tx);

        return lerp(hx0, hx1, ty);
    }

    /**
     * Remapping HOI4-like :
     * - mer très aplatie
     * - bas reliefs compressés
     * - montagnes mieux conservées
     */
    private static float shapeHeightHoi4Like(float h) {
        h = clampFloat(h, 0f, 1f);

        if (h < 0.18f) {
            return h * 0.05f;
        }

        float waterLiftStart = 0.18f;
        float waterLiftEnd = 0.26f;
        if (h < waterLiftEnd) {
            float t = invLerp(waterLiftStart, waterLiftEnd, h);
            t = smoothstep(t);
            float lifted = lerp(0.009f, 0.040f, t);
            return lifted;
        }

        float land = invLerp(0.18f, 1f, h);

        // Un peu moins de compression qu'avant
        land = (float) Math.pow(land, 1.00f);

        // Renforce légèrement les hauts reliefs
        float highMask = smoothstep(invLerp(0.52f, 1f, land));
        land += highMask * 0.11f * land;

        return clampFloat(land, 0f, 1f);
    }

    private static void buildIndices(
            int gridW,
            int gridH,
            int[] indices
    ) {
        int p = 0;

        for (int y = 0; y < gridH - 1; y++) {
            for (int x = 0; x < gridW - 1; x++) {
                int i0 = y * gridW + x;
                int i1 = i0 + 1;
                int i2 = i0 + gridW;
                int i3 = i2 + 1;

                indices[p++] = i0;
                indices[p++] = i2;
                indices[p++] = i1;

                indices[p++] = i1;
                indices[p++] = i2;
                indices[p++] = i3;
            }
        }
    }

    private static void buildNormals(
            int gridW,
            int gridH,
            float[] vertices,
            float[] normals
    ) {
        for (int gy = 0; gy < gridH; gy++) {
            for (int gx = 0; gx < gridW; gx++) {
                int left   = vertexIndex(Math.max(0, gx - 1), gy, gridW);
                int right  = vertexIndex(Math.min(gridW - 1, gx + 1), gy, gridW);
                int up     = vertexIndex(gx, Math.max(0, gy - 1), gridW);
                int down   = vertexIndex(gx, Math.min(gridH - 1, gy + 1), gridW);
                int center = vertexIndex(gx, gy, gridW);

                float lx = vertices[left * 3];
                float ly = vertices[left * 3 + 1];
                float lz = vertices[left * 3 + 2];

                float rx = vertices[right * 3];
                float ry = vertices[right * 3 + 1];
                float rz = vertices[right * 3 + 2];

                float ux = vertices[up * 3];
                float uy = vertices[up * 3 + 1];
                float uz = vertices[up * 3 + 2];

                float dx = vertices[down * 3];
                float dy = vertices[down * 3 + 1];
                float dz = vertices[down * 3 + 2];

                float sx = rx - lx;
                float sy = ry - ly;
                float sz = rz - lz;

                float tx = dx - ux;
                float ty = dy - uy;
                float tz = dz - uz;

                float nx = sy * tz - sz * ty;
                float ny = sz * tx - sx * tz;
                float nz = sx * ty - sy * tx;

                float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                if (len <= 0.000001f) {
                    nx = 0f;
                    ny = 0f;
                    nz = 1f;
                } else {
                    nx /= len;
                    ny /= len;
                    nz /= len;
                }

                normals[center * 3]     = nx;
                normals[center * 3 + 1] = ny;
                normals[center * 3 + 2] = nz;
            }
        }
    }

    private static int vertexIndex(int gx, int gy, int gridW) {
        return gy * gridW + gx;
    }

    private static float getHeightSafe(float[][] h, int x, int y) {
        x = clampInt(x, 0, h.length - 1);
        y = clampInt(y, 0, h[0].length - 1);
        return h[x][y];
    }

    private static int clampInt(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private static float clampFloat(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float invLerp(float a, float b, float v) {
        if (Math.abs(b - a) < 0.000001f) return 0f;
        return clampFloat((v - a) / (b - a), 0f, 1f);
    }

    private static float smoothstep(float t) {
        t = clampFloat(t, 0f, 1f);
        return t * t * (3f - 2f * t);
    }

    private static ReliefTerrainMesh emptyMesh() {
        return new ReliefTerrainMesh(
                new float[0],
                new float[0],
                new float[0],
                new int[0],
                0,
                0,
                0,
                0,
                1
        );
    }
}