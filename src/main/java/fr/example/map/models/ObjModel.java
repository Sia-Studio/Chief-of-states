// file: src/main/java/fr/example/map/models/ObjModel.java
package fr.example.map.models;

import java.io.File;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public final class ObjModel {

    private final File sourceObjFile;
    private final List<ObjMesh> meshes;
    private final Map<String, ObjMaterial> materials;

    private final float minX;
    private final float minY;
    private final float minZ;
    private final float maxX;
    private final float maxY;
    private final float maxZ;

    public ObjModel(
            File sourceObjFile,
            List<ObjMesh> meshes,
            Map<String, ObjMaterial> materials,
            float minX,
            float minY,
            float minZ,
            float maxX,
            float maxY,
            float maxZ
    ) {
        this.sourceObjFile = sourceObjFile;
        this.meshes = meshes == null ? Collections.emptyList() : List.copyOf(meshes);
        this.materials = materials == null ? Collections.emptyMap() : Collections.unmodifiableMap(materials);
        this.minX = minX;
        this.minY = minY;
        this.minZ = minZ;
        this.maxX = maxX;
        this.maxY = maxY;
        this.maxZ = maxZ;
    }

    public File getSourceObjFile() {
        return sourceObjFile;
    }

    public List<ObjMesh> getMeshes() {
        return meshes;
    }

    public Map<String, ObjMaterial> getMaterials() {
        return materials;
    }

    public ObjMaterial getMaterial(String name) {
        if (name == null || name.isBlank()) {
            return materials.get("default");
        }
        ObjMaterial m = materials.get(name);
        if (m != null) return m;
        return materials.get("default");
    }

    public float getMinX() {
        return minX;
    }

    public float getMinY() {
        return minY;
    }

    public float getMinZ() {
        return minZ;
    }

    public float getMaxX() {
        return maxX;
    }

    public float getMaxY() {
        return maxY;
    }

    public float getMaxZ() {
        return maxZ;
    }

    public float getSizeX() {
        return Math.max(0.0001f, maxX - minX);
    }

    public float getSizeY() {
        return Math.max(0.0001f, maxY - minY);
    }

    public float getSizeZ() {
        return Math.max(0.0001f, maxZ - minZ);
    }

    public float getCenterX() {
        return (minX + maxX) * 0.5f;
    }

    public float getCenterY() {
        return (minY + maxY) * 0.5f;
    }

    public float getCenterZ() {
        return (minZ + maxZ) * 0.5f;
    }

    public boolean isValid() {
        return !meshes.isEmpty();
    }
}