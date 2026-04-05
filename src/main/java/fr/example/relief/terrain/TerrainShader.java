package fr.example.relief.terrain;

import fr.example.relief.shader.ShaderProgram;

public final class TerrainShader {

    private final ShaderProgram program;

    public TerrainShader(String vertexSource, String fragmentSource) {
        this.program = new ShaderProgram(vertexSource, fragmentSource);
    }

    public boolean isValid() {
        return program != null && program.isValid();
    }

    public int getProgramId() {
        return program.getProgramId();
    }

    public void bind() {
        program.bind();
    }

    public void destroy() {
        if (program != null) {
            program.destroy();
        }
    }

    public void setMvp(float[] mvp) {
        program.setUniformMat4("uMvp", mvp);
    }

    public void setHeightScale(float value) {
        program.setUniform1f("uHeightScale", value);
    }

    public void setTiltRad(float value) {
        program.setUniform1f("uTiltRad", value);
    }

    public void setLightDir(float x, float y, float z) {
        program.setUniform3f("uLightDir", x, y, z);
    }

    public void setAmbient(float value) {
        program.setUniform1f("uAmbientStrength", value);
    }

    public void setDiffuse(float value) {
        program.setUniform1f("uDiffuseStrength", value);
    }

    public void setRidge(float value) {
        program.setUniform1f("uRidgeStrength", value);
    }

    public void setBaseTexUnit(int unit) {
        program.setUniform1i("uBaseTex", unit);
    }

    public void setTerrainAtlasTexUnit(int unit) {
        program.setUniform1i("uTerrainAtlasTex", unit);
    }

    public void setTerrainIndexTexUnit(int unit) {
        program.setUniform1i("uTerrainIndexTex", unit);
    }

    public void setWaterTexUnit(int unit) {
        program.setUniform1i("uWaterTex", unit);
    }

    public void setWaterMaskTexUnit(int unit) {
        program.setUniform1i("uWaterMaskTex", unit);
    }

    public void setLegacyGrassTexUnit(int unit) {
        program.setUniform1i("uGrassTex", unit);
    }

    public void setLegacyRockTexUnit(int unit) {
        program.setUniform1i("uRockTex", unit);
    }

    public void setLegacySnowTexUnit(int unit) {
        program.setUniform1i("uSnowTex", unit);
    }

    public void setLegacyTerrainMaskTexUnit(int unit) {
        program.setUniform1i("uTerrainMaskTex", unit);
    }

    public void setUseBaseTex(boolean value) {
        program.setUniform1i("uUseBaseTex", value ? 1 : 0);
    }

    public void setUseAtlas(boolean value) {
        program.setUniform1i("uUseTerrainAtlas", value ? 1 : 0);
    }

    public void setUseLegacyMultiTerrain(boolean value) {
        program.setUniform1i("uEnableMultiTerrainTextures", value ? 1 : 0);
    }

    public void setUseWater(boolean value) {
        program.setUniform1i("uEnableWater", value ? 1 : 0);
    }

    public void setAtlasGrid(int cols, int rows) {
        program.setUniform1f("uAtlasCols", cols);
        program.setUniform1f("uAtlasRows", rows);
    }

    public void setAtlasTiling(float tiling) {
        program.setUniform1f("uTerrainAtlasTiling", tiling);
    }

    public void setBaseMapTintStrength(float value) {
        program.setUniform1f("uBaseMapTintStrength", value);
    }

    public void setLegacyGrassSlopeStart(float value) {
        program.setUniform1f("uGrassSlopeStart", value);
    }

    public void setLegacyRockSlopeStart(float value) {
        program.setUniform1f("uRockSlopeStart", value);
    }

    public void setLegacySnowHeightStart(float value) {
        program.setUniform1f("uSnowHeightStart", value);
    }

    public void setLegacySnowHeightFull(float value) {
        program.setUniform1f("uSnowHeightFull", value);
    }

    public void setLegacyTerrainTintStrength(float value) {
        program.setUniform1f("uTerrainTintStrength", value);
    }

    public void setLegacyValleyDarkenStrength(float value) {
        program.setUniform1f("uValleyDarkenStrength", value);
    }

    public void setLegacyGrassTiling(float value) {
        program.setUniform1f("uGrassTiling", value);
    }

    public void setLegacyRockTiling(float value) {
        program.setUniform1f("uRockTiling", value);
    }

    public void setLegacySnowTiling(float value) {
        program.setUniform1f("uSnowTiling", value);
    }

    public void setTime(float value) {
        program.setUniform1f("uTime", value);
    }

    public void setWaterAlpha(float value) {
        program.setUniform1f("uWaterAlpha", value);
    }

    public void setWaterTiling(float value) {
        program.setUniform1f("uWaterTiling", value);
    }

    public void setWaterSpeeds(float s1x, float s1y, float s2x, float s2y) {
        program.setUniform1f("uWaterSpeed1X", s1x);
        program.setUniform1f("uWaterSpeed1Y", s1y);
        program.setUniform1f("uWaterSpeed2X", s2x);
        program.setUniform1f("uWaterSpeed2Y", s2y);
    }

    public void setWaterDetailStrength(float value) {
        program.setUniform1f("uWaterDetailStrength", value);
    }

    public void setWaterShineStrength(float value) {
        program.setUniform1f("uWaterShineStrength", value);
    }

    public void setWaterBaseDarken(float value) {
        program.setUniform1f("uWaterBaseDarken", value);
    }

    public ShaderProgram getProgram() {
        return program;
    }
}