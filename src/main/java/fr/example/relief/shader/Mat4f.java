// file: src/main/java/fr/example/relief/shader/Mat4f.java
package fr.example.relief.shader;

public final class Mat4f {

    private Mat4f() {}

    public static float[] identity() {
        return new float[]{
                1f, 0f, 0f, 0f,
                0f, 1f, 0f, 0f,
                0f, 0f, 1f, 0f,
                0f, 0f, 0f, 1f
        };
    }

    public static float[] translate(float x, float y, float z) {
        return new float[]{
                1f, 0f, 0f, 0f,
                0f, 1f, 0f, 0f,
                0f, 0f, 1f, 0f,
                x,  y,  z,  1f
        };
    }

    public static float[] scale(float x, float y, float z) {
        return new float[]{
                x,  0f, 0f, 0f,
                0f, y,  0f, 0f,
                0f, 0f, z,  0f,
                0f, 0f, 0f, 1f
        };
    }

    public static float[] rotateX(float radians) {
        float c = (float) Math.cos(radians);
        float s = (float) Math.sin(radians);

        return new float[]{
                1f, 0f, 0f, 0f,
                0f, c,  s,  0f,
                0f, -s, c,  0f,
                0f, 0f, 0f, 1f
        };
    }

    public static float[] rotateY(float radians) {
        float c = (float) Math.cos(radians);
        float s = (float) Math.sin(radians);

        return new float[]{
                c,  0f, -s, 0f,
                0f, 1f, 0f, 0f,
                s,  0f, c,  0f,
                0f, 0f, 0f, 1f
        };
    }

    public static float[] rotateZ(float radians) {
        float c = (float) Math.cos(radians);
        float s = (float) Math.sin(radians);

        return new float[]{
                c,  s,  0f, 0f,
                -s, c,  0f, 0f,
                0f, 0f, 1f, 0f,
                0f, 0f, 0f, 1f
        };
    }

    // =================================================
    // 🔥 PERSPECTIVE (clé pour vraie 3D)
    // =================================================
    public static float[] perspective(float fovDeg, float aspect, float near, float far) {
        float fovRad = (float) Math.toRadians(fovDeg);
        float f = 1f / (float) Math.tan(fovRad / 2f);

        float nf = 1f / (near - far);

        return new float[]{
                f / aspect, 0f, 0f, 0f,
                0f, f, 0f, 0f,
                0f, 0f, (far + near) * nf, -1f,
                0f, 0f, (2f * far * near) * nf, 0f
        };
    }

    public static float[] mul(float[] a, float[] b) {
        float[] out = new float[16];

        for (int col = 0; col < 4; col++) {
            for (int row = 0; row < 4; row++) {
                out[col * 4 + row] =
                        a[0 * 4 + row] * b[col * 4 + 0] +
                                a[1 * 4 + row] * b[col * 4 + 1] +
                                a[2 * 4 + row] * b[col * 4 + 2] +
                                a[3 * 4 + row] * b[col * 4 + 3];
            }
        }

        return out;
    }
}