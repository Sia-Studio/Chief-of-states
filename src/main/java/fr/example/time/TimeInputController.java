package fr.example.time;

import org.lwjgl.glfw.GLFW;

public class TimeInputController {

    private final TimeEngine engine;
    private boolean spacePrev;
    private boolean plusPrev;
    private boolean minusPrev;

    public TimeInputController(TimeEngine engine) {
        this.engine = engine;
    }

    public void update(long window) {

        boolean space =
                GLFW.glfwGetKey(window, GLFW.GLFW_KEY_SPACE)
                        == GLFW.GLFW_PRESS;

        boolean plus =
                GLFW.glfwGetKey(window, GLFW.GLFW_KEY_KP_ADD)
                        == GLFW.GLFW_PRESS
                        || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_EQUAL)
                        == GLFW.GLFW_PRESS;

        boolean minus =
                GLFW.glfwGetKey(window, GLFW.GLFW_KEY_KP_SUBTRACT)
                        == GLFW.GLFW_PRESS
                        || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_MINUS)
                        == GLFW.GLFW_PRESS;

        if (space && !spacePrev) {
            engine.togglePause();
        }

        if (plus && !plusPrev) {
            engine.increaseSpeed();
        }

        if (minus && !minusPrev) {
            engine.decreaseSpeed();
        }

        spacePrev = space;
        plusPrev = plus;
        minusPrev = minus;
    }
}
