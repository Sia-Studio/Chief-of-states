// file: src/main/java/fr/example/map/models/ObjMaterial.java
package fr.example.map.models;

public final class ObjMaterial {

    private final String name;
    private float kdR = 1f;
    private float kdG = 1f;
    private float kdB = 1f;
    private float kdA = 1f;

    private String diffuseTexturePath;
    private int diffuseTextureId;

    public ObjMaterial(String name) {
        this.name = name == null ? "default" : name.trim();
    }

    public String getName() {
        return name;
    }

    public float getKdR() {
        return kdR;
    }

    public float getKdG() {
        return kdG;
    }

    public float getKdB() {
        return kdB;
    }

    public float getKdA() {
        return kdA;
    }

    public void setKd(float r, float g, float b) {
        this.kdR = clamp01(r);
        this.kdG = clamp01(g);
        this.kdB = clamp01(b);
    }

    public void setAlpha(float a) {
        this.kdA = clamp01(a);
    }

    public String getDiffuseTexturePath() {
        return diffuseTexturePath;
    }

    public void setDiffuseTexturePath(String diffuseTexturePath) {
        this.diffuseTexturePath = diffuseTexturePath;
    }

    public int getDiffuseTextureId() {
        return diffuseTextureId;
    }

    public void setDiffuseTextureId(int diffuseTextureId) {
        this.diffuseTextureId = diffuseTextureId;
    }

    private float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}