// file: src/main/java/fr/example/Main.java
package fr.example;

import fr.example.characters.CharacterAssignmentService;
import fr.example.diplomacy.DiplomaticActionService;
import fr.example.game.*;
import fr.example.gui.*;
import fr.example.gui.diplomacy.DiplomacyGuiController;
import fr.example.gui.market.MarketGuiController;
import fr.example.gui.politics.PoliticalGuiController;
import fr.example.gui.topbar.TopBarGuiController;
import fr.example.map.*;
import fr.example.map.country.CountryData;
import fr.example.map.country.selection.CountrySelectionController;
import fr.example.map.models.RailModelRenderer;
import fr.example.map.mappanelgroup.MapViewport;
import fr.example.map.ui.StateInfoPanel;
import fr.example.map.ui.StateOverlayController;
import fr.example.relief.ReliefRenderer;
import fr.example.time.*;
import fr.example.ui.NanoVGRenderer;
import fr.example.ui.ScreenOverlayRenderer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;

import java.util.List;
import java.util.Map;

public class Main {

    public static void main(String[] args) throws Exception {

        long bootStart = System.nanoTime();

        if (!GLFW.glfwInit()) {
            throw new IllegalStateException("GLFW init failed");
        }

        long window = GLFW.glfwCreateWindow(
                1280, 720,
                "Chief of State WM",
                0, 0
        );

        if (window == 0) {
            throw new RuntimeException("Window creation failed");
        }

        GLFW.glfwMakeContextCurrent(window);
        GLFW.glfwSwapInterval(1);
        GL.createCapabilities();

        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glClearColor(0f, 0f, 0f, 1f);

        GLFW.glfwSetFramebufferSizeCallback(
                window,
                (w, width, height) -> {
                    GuiManager.setWindowSize(width, height);
                    GL11.glViewport(0, 0, width, height);
                }
        );

        GuiManager.setWindowSize(1280, 720);
        GL11.glViewport(0, 0, 1280, 720);

        NanoVGRenderer.init();
        GuiManager.init();

        StartupData startup = StartupLoader.load();

        List<CountryData> countryList = startup.countryList;
        Map<String, State> states = startup.states;

        DiplomaticActionService.injectGuiLabels();

        // =========================================================
        // ✅ MAP (COMPATIBLE TES CLASSES)
        // =========================================================

        // ✔ constructeur correct
        MapViewport viewport = new MapViewport(1280, 720);

        ReliefRenderer reliefRenderer = new ReliefRenderer(null);

        // ✔ constructeur correct (OBLIGATOIRE)
        RailModelRenderer railRenderer =
                new RailModelRenderer(
                        "resources_ldn/models/rail/rail.obj",
                        2048,   // map width (à ajuster si besoin)
                        2048    // map height
                );

        int baseTexture = uploadTexture(startup.politicalMap);

        MapPanel mapPanel =
                new MapPanel(
                        viewport,
                        reliefRenderer,
                        railRenderer,
                        baseTexture
                );

        // =========================================================
        // INPUT
        // =========================================================

        MapInputController mapInput =
                new MapInputController(mapPanel);

        GLFW.glfwSetMouseButtonCallback(
                window,
                (w, button, action, mods) -> {
                    double[] mx = new double[1];
                    double[] my = new double[1];
                    GLFW.glfwGetCursorPos(w, mx, my);

                    mapInput.onMouseButton(
                            button, action,
                            mx[0], my[0],
                            w
                    );
                }
        );

        GLFW.glfwSetCursorPosCallback(
                window,
                (w, x, y) -> mapInput.onMouseMove(x, y, w)
        );

        GLFW.glfwSetScrollCallback(
                window,
                (w, xoff, yoff) -> {
                    double[] mx = new double[1];
                    double[] my = new double[1];
                    GLFW.glfwGetCursorPos(w, mx, my);

                    mapInput.onScroll(
                            yoff,
                            w,
                            mx[0],
                            my[0]
                    );
                }
        );

        // =========================================================
        // GAME INIT
        // =========================================================

        GameInit.init();

        World world = new World(GameInit.getArmyService());
        world.setStatesMap(states);
        GameContext.setWorld(world);

        CountrySelectionController.start(countryList, mapPanel);
        GameStateManager.set(GameState.COUNTRY_SELECTION);
        GuiManager.open("country_selection");

        GameTime gameTime = new GameTime();
        TimeEngine timeEngine = new TimeEngine(gameTime);
        GameContext.setTimeEngine(timeEngine);

        TimeInputController timeInput =
                new TimeInputController(timeEngine);

        new Thread(timeEngine, "TimeEngine").start();

        long bootEnd = System.nanoTime();
        System.out.println("[BOOT] total main startup ms=" + ((bootEnd - bootStart) / 1_000_000.0));

        GameState previousState = GameStateManager.get();

        // =========================================================
        // LOOP
        // =========================================================

        while (!GLFW.glfwWindowShouldClose(window)) {

            GLFW.glfwPollEvents();

            timeInput.update(window);
            TimeGuiController.update(timeEngine);

            if (GameStateManager.get() == GameState.IN_GAME) {
                TopBarGuiController.update();
                PoliticalGuiController.update();
                DiplomacyGuiController.update();
                MarketGuiController.update();
            }

            GuiManager.update(window);
            mapInput.update(window);
            mapPanel.update(window);
            StateOverlayController.update();

            var clicked = GuiContext.consumeClickedButtons();

            GuiActionDispatcher.update(clicked);
            GuiContext.resetFrameInput();

            GameState currentState = GameStateManager.get();
            if (previousState != currentState) {

                if (previousState == GameState.COUNTRY_SELECTION
                        && currentState == GameState.IN_GAME) {

                    GuiManager.close();
                    GuiManager.openPersistent("topbar");
                    GuiManager.openPersistent("timebar");

                    InGameInitializer.init();

                    CharacterAssignmentService.initForCountry(
                            GameContext.getPlayerCountry().getData()
                    );
                }

                previousState = currentState;
            }

            // =========================
            // RENDER MAP
            // =========================
            mapPanel.render(window);

            // =========================
            // GUI
            // =========================
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(
                    GL11.GL_SRC_ALPHA,
                    GL11.GL_ONE_MINUS_SRC_ALPHA
            );

            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glLoadIdentity();
            GL11.glOrtho(
                    0,
                    GuiManager.getWindowWidth(),
                    GuiManager.getWindowHeight(),
                    0,
                    -1,
                    1
            );

            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glLoadIdentity();

            if (GameContext.getFlag("debug_red_filter")) {
                ScreenOverlayRenderer.drawRedFilter(
                        GuiManager.getWindowWidth(),
                        GuiManager.getWindowHeight()
                );
            }

            GuiManager.render();
            GuiManager.renderNanoVG();

            double[] mx = new double[1];
            double[] my = new double[1];
            GLFW.glfwGetCursorPos(window, mx, my);

            boolean mouseOverGui =
                    GuiManager.isMouseOverGui(window, mx[0], my[0]);

            if (!mouseOverGui) {
                StateInfoPanel.render(
                        (float) mx[0],
                        (float) my[0],
                        mapPanel.getHoveredState(),
                        mapPanel.getHoveredCanton(),
                        (int) mapPanel.getHoveredMapX(),
                        (int) mapPanel.getHoveredMapY(),
                        mapPanel.getHoveredMapZ(),
                        GuiManager.getWindowWidth(),
                        GuiManager.getWindowHeight()
                );
            }

            GuiManager.renderTopmostTooltipsNanoVG();

            GLFW.glfwSwapBuffers(window);
        }

        timeEngine.stop();
        mapPanel.dispose(); // OK si ajouté
        NanoVGRenderer.cleanup();
        GLFW.glfwDestroyWindow(window);
        GLFW.glfwTerminate();
    }

    private static int uploadTexture(java.awt.image.BufferedImage img) {

        int texId = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texId);

        int width = img.getWidth();
        int height = img.getHeight();

        int[] pixels = new int[width * height];
        img.getRGB(0, 0, width, height, pixels, 0, width);

        java.nio.ByteBuffer buffer =
                org.lwjgl.BufferUtils.createByteBuffer(width * height * 4);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int pixel = pixels[y * width + x];

                buffer.put((byte) ((pixel >> 16) & 0xFF)); // R
                buffer.put((byte) ((pixel >> 8) & 0xFF));  // G
                buffer.put((byte) (pixel & 0xFF));         // B
                buffer.put((byte) ((pixel >> 24) & 0xFF)); // A
            }
        }

        buffer.flip();

        GL11.glTexImage2D(
                GL11.GL_TEXTURE_2D,
                0,
                GL11.GL_RGBA,
                width,
                height,
                0,
                GL11.GL_RGBA,
                GL11.GL_UNSIGNED_BYTE,
                buffer
        );

        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);

        return texId;
    }
}