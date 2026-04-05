// file: src/main/java/fr/example/relief/shader/ReliefShaderSources.java
package fr.example.relief.shader;

public final class ReliefShaderSources {

    private ReliefShaderSources() {}

    public static final String VERTEX_SHADER =
            "#version 330 core\n" +
                    "layout(location = 0) in vec3 aPos;\n" +
                    "layout(location = 1) in vec2 aUv;\n" +
                    "layout(location = 2) in vec3 aNormal;\n" +
                    "\n" +
                    "uniform mat4 uMvp;\n" +
                    "uniform float uHeightScale;\n" +
                    "uniform float uTiltRad;\n" +
                    "\n" +
                    "out vec2 vUv;\n" +
                    "out vec3 vNormal;\n" +
                    "out float vHeight01;\n" +
                    "\n" +
                    "vec3 rotateX(vec3 v, float a) {\n" +
                    "    float c = cos(a);\n" +
                    "    float s = sin(a);\n" +
                    "    return vec3(v.x, v.y * c - v.z * s, v.y * s + v.z * c);\n" +
                    "}\n" +
                    "\n" +
                    "void main() {\n" +
                    "    vUv = aUv;\n" +
                    "\n" +
                    "    vNormal = normalize(rotateX(aNormal, uTiltRad));\n" +
                    "\n" +
                    "    vHeight01 = (uHeightScale > 0.0001)\n" +
                    "        ? clamp(aPos.z / uHeightScale, 0.0, 1.0)\n" +
                    "        : 0.0;\n" +
                    "\n" +
                    "    // 🔥 vraie 3D\n" +
                    "    gl_Position = uMvp * vec4(aPos, 1.0);\n" +
                    "}\n";

    public static final String FRAGMENT_SHADER =
            "#version 330 core\n" +
                    "in vec2 vUv;\n" +
                    "in vec3 vNormal;\n" +
                    "in float vHeight01;\n" +
                    "\n" +
                    "out vec4 fragColor;\n" +
                    "\n" +
                    "uniform sampler2D uBaseTex;\n" +
                    "uniform sampler2D uGrassTex;\n" +
                    "uniform sampler2D uRockTex;\n" +
                    "uniform sampler2D uSnowTex;\n" +
                    "uniform sampler2D uTerrainMaskTex;\n" +
                    "uniform sampler2D uWaterTex;\n" +
                    "uniform sampler2D uWaterMaskTex;\n" +
                    "uniform sampler2D uRiverDataTex;\n" +
                    "\n" +
                    "void main() {\n" +
                    "    vec3 color = texture(uBaseTex, vUv).rgb;\n" +
                    "    fragColor = vec4(color, 1.0);\n" +
                    "}\n";
}