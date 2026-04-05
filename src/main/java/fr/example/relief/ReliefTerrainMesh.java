// file: src/main/java/fr/example/relief/ReliefTerrainMesh.java
package fr.example.relief;

/**
 * Mesh terrain généré depuis la heightmap.
 *
 * Contient toutes les données nécessaires au rendu.
 */
public final class ReliefTerrainMesh {

    // =================================================
    // VERTICES
    // =================================================

    /**
     * Positions XYZ des vertices
     */
    public final float[] vertices;

    /**
     * Coordonnées UV
     */
    public final float[] uvs;

    /**
     * Normales pour shading
     */
    public final float[] normals;

    /**
     * Indices triangles
     */
    public final int[] indices;

    // =================================================
    // DIMENSIONS
    // =================================================

    public final int mapWidth;
    public final int mapHeight;

    public final int gridWidth;
    public final int gridHeight;

    public final int step;

    // =================================================
    // CONSTRUCTOR
    // =================================================

    public ReliefTerrainMesh(
            float[] vertices,
            float[] uvs,
            float[] normals,
            int[] indices,
            int mapWidth,
            int mapHeight,
            int gridWidth,
            int gridHeight,
            int step
    ) {
        this.vertices = vertices;
        this.uvs = uvs;
        this.normals = normals;
        this.indices = indices;

        this.mapWidth = mapWidth;
        this.mapHeight = mapHeight;

        this.gridWidth = gridWidth;
        this.gridHeight = gridHeight;

        this.step = step;
    }

    // =================================================
    // GETTERS (🔥 AJOUT IMPORTANT)
    // =================================================

    public float[] getVertices() {
        return vertices;
    }

    public float[] getUvs() {
        return uvs;
    }

    public float[] getNormals() {
        return normals;
    }

    public int[] getIndices() {
        return indices;
    }

    public int getMapWidth() {
        return mapWidth;
    }

    public int getMapHeight() {
        return mapHeight;
    }

    public int getGridWidth() {
        return gridWidth;
    }

    public int getGridHeight() {
        return gridHeight;
    }

    public int getStep() {
        return step;
    }

    // =================================================
    // STATS
    // =================================================

    public int getVertexCount() {
        return vertices.length / 3;
    }

    public int getTriangleCount() {
        return indices.length / 3;
    }

    public int getIndexCount() {
        return indices.length;
    }
}