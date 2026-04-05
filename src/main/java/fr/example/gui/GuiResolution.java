package fr.example.gui;

import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWVidMode;

public final class GuiResolution {

    private static int width;
    private static int height;

    private GuiResolution() {}

    public static void update() {
        GLFWVidMode vm =
                GLFW.glfwGetVideoMode(GLFW.glfwGetPrimaryMonitor());
        width = vm.width();
        height = vm.height();
    }

    public static int getWidth() {
        return width;
    }

    public static int getHeight() {
        return height;
    }
}
