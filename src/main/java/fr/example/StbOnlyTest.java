package fr.example;

import fr.example.ui.TextRenderer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;

public class StbOnlyTest {

    public static void main(String[] args) {
        GLFW.glfwInit();
        long w = GLFW.glfwCreateWindow(800, 600, "test", 0, 0);
        GLFW.glfwMakeContextCurrent(w);
        GL.createCapabilities();

        TextRenderer.init("resources_ldn/fonts/Verdana.ttf");

        while (!GLFW.glfwWindowShouldClose(w)) {
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            TextRenderer.drawText("HELLO", 50, 50);
            GLFW.glfwSwapBuffers(w);
            GLFW.glfwPollEvents();
        }
    }
}

