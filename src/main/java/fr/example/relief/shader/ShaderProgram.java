package fr.example.relief.shader;

import org.lwjgl.system.MemoryStack;

import java.nio.FloatBuffer;

import static org.lwjgl.opengl.GL11.GL_FALSE;
import static org.lwjgl.opengl.GL20.*;

/**
 * Wrapper shader minimal.
 */
public final class ShaderProgram {

    private final int programId;
    private boolean valid = false;

    public ShaderProgram(String vertexSource, String fragmentSource) {
        int vs = compile(GL_VERTEX_SHADER, vertexSource);
        int fs = compile(GL_FRAGMENT_SHADER, fragmentSource);

        int program = glCreateProgram();
        glAttachShader(program, vs);
        glAttachShader(program, fs);
        glLinkProgram(program);

        int linked = glGetProgrami(program, GL_LINK_STATUS);
        if (linked == GL_FALSE) {
            String log = glGetProgramInfoLog(program);
            glDeleteShader(vs);
            glDeleteShader(fs);
            glDeleteProgram(program);
            throw new IllegalStateException("[SHADER] Program link failed:\n" + log);
        }

        glDetachShader(program, vs);
        glDetachShader(program, fs);
        glDeleteShader(vs);
        glDeleteShader(fs);

        this.programId = program;
        this.valid = true;
    }

    public void bind() {
        if (!valid) return;
        glUseProgram(programId);
    }

    public void unbind() {
        glUseProgram(0);
    }

    public void destroy() {
        if (!valid) return;
        glDeleteProgram(programId);
        valid = false;
    }

    public boolean isValid() {
        return valid;
    }

    public int getProgramId() {
        return programId;
    }

    public void setUniform1i(String name, int value) {
        int loc = glGetUniformLocation(programId, name);
        if (loc < 0) return;
        glUniform1i(loc, value);
    }

    public void setUniform1f(String name, float value) {
        int loc = glGetUniformLocation(programId, name);
        if (loc < 0) return;
        glUniform1f(loc, value);
    }

    public void setUniform3f(String name, float x, float y, float z) {
        int loc = glGetUniformLocation(programId, name);
        if (loc < 0) return;
        glUniform3f(loc, x, y, z);
    }

    public void setUniformMat4(String name, float[] mat4ColumnMajor) {
        if (mat4ColumnMajor == null || mat4ColumnMajor.length != 16) return;

        int loc = glGetUniformLocation(programId, name);
        if (loc < 0) return;

        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer fb = stack.mallocFloat(16);
            fb.put(mat4ColumnMajor).flip();
            glUniformMatrix4fv(loc, false, fb);
        }
    }

    private static int compile(int type, String source) {
        int shader = glCreateShader(type);
        glShaderSource(shader, source);
        glCompileShader(shader);

        int ok = glGetShaderi(shader, GL_COMPILE_STATUS);
        if (ok == GL_FALSE) {
            String log = glGetShaderInfoLog(shader);
            glDeleteShader(shader);
            String typeName = (type == GL_VERTEX_SHADER) ? "VERTEX" : "FRAGMENT";
            throw new IllegalStateException("[SHADER] " + typeName + " compile failed:\n" + log);
        }

        return shader;
    }
}