// file: src/main/java/fr/example/map/models/ObjMesh.java
package fr.example.map.models;

public final class ObjMesh {

    private final String name;
    private final String materialName;

    /**
     * Triangles dé-indexés :
     * 3 floats par vertex pour positions / normals
     * 2 floats par vertex pour UV
     */
    private final float[] positions;
    private final float[] normals;
    private final float[] uvs;

    private int displayListId;

    public ObjMesh(
            String name,
            String materialName,
            float[] positions,
            float[] normals,
            float[] uvs
    ) {
        this.name = name == null ? "mesh" : name.trim();
        this.materialName = materialName == null ? "default" : materialName.trim();
        this.positions = positions == null ? new float[0] : positions;
        this.normals = normals == null ? new float[0] : normals;
        this.uvs = uvs == null ? new float[0] : uvs;
    }

    public String getName() {
        return name;
    }

    public String getMaterialName() {
        return materialName;
    }

    public float[] getPositions() {
        return positions;
    }

    public float[] getNormals() {
        return normals;
    }

    public float[] getUvs() {
        return uvs;
    }

    public int getVertexCount() {
        return positions.length / 3;
    }

    public boolean hasNormals() {
        return normals.length >= positions.length;
    }

    public boolean hasUvs() {
        return uvs.length >= (getVertexCount() * 2);
    }

    public int getDisplayListId() {
        return displayListId;
    }

    public void setDisplayListId(int displayListId) {
        this.displayListId = displayListId;
    }
}