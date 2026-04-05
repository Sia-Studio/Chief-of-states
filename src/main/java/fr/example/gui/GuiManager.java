// file: src/main/java/fr/example/gui/GuiManager.java
package fr.example.gui;

import fr.example.buildings.construction.ConstructionMode;
import fr.example.events.gui.EventGuiController;
import fr.example.gui.advisors.AdvisorGuiController;
import fr.example.gui.buildings.BuildingsGuiController;
import fr.example.gui.diplomacy.DiplomacyGuiController;
import fr.example.gui.diplomacy.DiplomacyPartiesGuiController;
import fr.example.gui.economy.EconomyGuiController;
import fr.example.gui.laws.LawsListGuiController;
import fr.example.gui.market.MarketGuiController;
import fr.example.gui.nationalsituation.NationalSituationGuiController;
import fr.example.gui.nationalprojects.NationalProjectsGuiController;
import fr.example.gui.nationalprojects.NationalProjectsPolicyController;
import fr.example.gui.parser.GuiParser;
import fr.example.gui.parties.PartiesGuiController;
import fr.example.gui.politics.PoliticalGuiController;
import fr.example.gui.territories.TerritoriesGuiController;
import fr.example.ui.NanoVGRenderer;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

import static org.lwjgl.opengl.GL11.*;

public final class GuiManager {

    private static final Path GUI_ROOT = Paths.get("resources_ldn", "gui");
    private static final Map<String, Path> GUI_FILES = new HashMap<>();

    private static GuiScreen currentScreen;
    private static String currentScreenId;

    private static final Map<String, GuiScreen> persistentScreens = new HashMap<>();

    private static int windowWidth  = 1280;
    private static int windowHeight = 720;

    private static final String TIMEBAR_ID = "timebar";
    private static boolean timebarEnabled = false;

    private GuiManager() {}

    public static void loadAll() {
        GUI_FILES.clear();
        try (var stream = Files.walk(GUI_ROOT)) {
            stream.filter(p -> p.toString().endsWith(".gui"))
                    .forEach(p -> {
                        String id = p.getFileName().toString().replace(".gui", "");
                        GUI_FILES.put(id, p);
                    });
        } catch (Exception e) {
            throw new RuntimeException("Failed to load GUI files", e);
        }
        System.out.println("[GUI] Loaded " + GUI_FILES.size() + " GUI files");
    }

    public static void enableTimebarAfterCountrySelection() {
        timebarEnabled = true;
        ensureTimebarPersistent();
    }

    public static void disableTimebar() {
        timebarEnabled = false;
        closePersistent(TIMEBAR_ID);
    }

    private static void ensureTimebarPersistent() {
        if (!timebarEnabled) return;
        if (persistentScreens.containsKey(TIMEBAR_ID)) return;

        Path file = GUI_FILES.get(TIMEBAR_ID);
        if (file == null) {
            System.err.println("[GUI] timebar missing (no gui file id=" + TIMEBAR_ID + ")");
            return;
        }

        try {
            GuiScreen s = GuiParser.parse(file);
            s.onOpen();
            s.setActive(true);
            s.forceLayoutResolve();
            persistentScreens.put(TIMEBAR_ID, s);
            System.out.println("[GUI] open persistent: " + TIMEBAR_ID);
        } catch (Exception e) {
            System.err.println("[GUI] ensure timebar failed: " + e.getMessage());
        }
    }

    private static void syncFramebufferSize(long window) {
        if (window == 0) return;

        int[] fw = new int[1];
        int[] fh = new int[1];
        GLFW.glfwGetFramebufferSize(window, fw, fh);

        int fbW = Math.max(1, fw[0]);
        int fbH = Math.max(1, fh[0]);

        if (fbW != windowWidth || fbH != windowHeight) resize(fbW, fbH);
    }

    private static void stopConstructionModeIfLeavingBuildings(String nextScreenId) {
        String cur = currentScreenId;

        boolean leavingBuildings =
                cur != null
                        && "buildings".equalsIgnoreCase(cur)
                        && (nextScreenId == null || !"buildings".equalsIgnoreCase(nextScreenId));

        if (leavingBuildings && ConstructionMode.isActive()) {
            ConstructionMode.exit();
            GuiContext.set("buildings.preview", "");
        }
    }

    public static void open(String screenId) {
        Path file = GUI_FILES.get(screenId);
        if (file == null) {
            System.err.println("[GUI] Unknown GUI: " + screenId);
            return;
        }

        System.out.println("[GUI][OPEN] screenId=" + screenId + " file=" + file);

        stopConstructionModeIfLeavingBuildings(screenId);

        if (currentScreen != null) currentScreen.onClose();

        GuiOverlayManager.closeTab();
        GuiTooltip.hide();

        currentScreenId = screenId;
        currentScreen = GuiParser.parse(file);
        currentScreen.onOpen();

        if ("policy".equals(screenId)) {
            PoliticalGuiController.update();
            AdvisorGuiController.update();
            NationalSituationGuiController.update();
            NationalProjectsPolicyController.updateForPlayerCountry();
        }

        if ("diplomacy".equals(screenId) || "player_diplomacy".equals(screenId)) {
            DiplomacyGuiController.update();
        }

        if ("buildings".equals(screenId)) BuildingsGuiController.update();
        if ("market".equals(screenId)) MarketGuiController.onOpen();
        if ("territories".equals(screenId)) TerritoriesGuiController.onOpen();
        if ("population".equals(screenId)) fr.example.gui.population.PopulationGuiController.update();
        if ("economy".equals(screenId)) EconomyGuiController.onOpen();

        if ("national_projects".equals(screenId)) {
            System.out.println("[NPROJECTS][HOOK] GuiManager.open -> NationalProjectsGuiController.onOpen()");
            NationalProjectsGuiController.onOpen();
        }
    }

    public static void openTab(String tabId) {
        Path file = GUI_FILES.get(tabId);
        if (file == null) {
            System.err.println("[GUI][TAB] Unknown tab: " + tabId);
            return;
        }

        stopConstructionModeIfLeavingBuildings(tabId);

        GuiOverlayManager.openTab(currentScreen, tabId, file);
        refreshControllerForOpenedTab(tabId);
    }

    public static void openPopup(String popupId) {
        Path file = GUI_FILES.get(popupId);
        if (file == null) {
            System.err.println("[GUI][POPUP] Unknown popup: " + popupId);
            return;
        }
        GuiPopupManager.openPopup(popupId, file);
    }

    public static void closeTopPopup() { GuiPopupManager.closeTopPopup(); }
    public static boolean hasPopup() { return GuiPopupManager.hasPopup(); }

    private static void refreshControllerForOpenedTab(String tabId) {
        if (tabId == null) return;

        switch (tabId) {
            case "advisors":
            case "advisors_selection":
                AdvisorGuiController.update();
                break;
            case "national_situation":
                NationalSituationGuiController.update();
                break;
            case "parties":
                PartiesGuiController.update();
                break;
            case "diplomacy_parties":
                DiplomacyPartiesGuiController.refreshCurrent();
                break;
            case "laws_list":
                LawsListGuiController.refreshCurrentOpen();
                break;
            default:
                break;
        }
    }

    public static void update(long window) {

        syncFramebufferSize(window);
        ensureTimebarPersistent();

        GuiContext.resetFrameInput();

        if ("policy".equals(currentScreenId)) {
            PoliticalGuiController.update();
        }

        if ("diplomacy".equals(currentScreenId) || "player_diplomacy".equals(currentScreenId)) {
            DiplomacyGuiController.update();
        }

        if ("buildings".equals(currentScreenId)) BuildingsGuiController.update();
        if ("market".equals(currentScreenId)) MarketGuiController.update();
        if ("economy".equals(currentScreenId)) EconomyGuiController.update();
        if ("territories".equals(currentScreenId)) TerritoriesGuiController.update();
        if ("population".equals(currentScreenId)) fr.example.gui.population.PopulationGuiController.update();
        if ("national_projects".equals(currentScreenId)) NationalProjectsGuiController.update();

        EventGuiController.update();

        if (GuiPopupManager.hasPopup()) {
            GuiPopupManager.update(window);
            updateTooltip(window);
            return;
        }

        EventGuiController.updateMinimizedBar(window);

        if (GuiOverlayManager.hasActiveTab()) {
            String active = GuiOverlayManager.getActiveTabId();

            if ("advisors".equals(active) || "advisors_selection".equals(active)) {
                AdvisorGuiController.update();
            } else if ("national_situation".equals(active)) {
                NationalSituationGuiController.update();
            } else if ("diplomacy_parties".equals(active)) {
                DiplomacyPartiesGuiController.refreshCurrent();
            } else if ("laws_list".equals(active)) {
                LawsListGuiController.refreshCurrentOpen();
            }
        }

        if (currentScreen != null) currentScreen.update(window);

        for (GuiScreen s : persistentScreens.values()) s.update(window);

        GuiOverlayManager.update(window);

        updateTooltip(window);
    }

    private static void updateTooltip(long window) {
        if (window == 0) {
            GuiTooltip.hide();
            return;
        }

        double[] mx = new double[1];
        double[] my = new double[1];
        GLFW.glfwGetCursorPos(window, mx, my);

        double[] fb = toFramebufferCoords(window, mx[0], my[0]);
        double fx = fb[0];
        double fy = fb[1];

        boolean leftDown = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        GuiContext.setFrameMouse((int) fx, (int) fy, leftDown);

        if (GuiContext.isMouseConsumed() && GuiContext.isMouseLeftDown()) {
            GuiTooltip.hide();
            return;
        }

        String tip = null;

        if (GuiPopupManager.hasPopup() && GuiPopupManager.isMouseOverTopPopup(fx, fy)) {
            GuiScreen top = GuiPopupManager.getTopPopup();
            if (top != null && top.isActive()) {
                tip = top.findTooltipAt(fx, fy);
            }
        }

        if ((tip == null || tip.isBlank())
                && GuiOverlayManager.hasActiveTab()
                && GuiOverlayManager.isMouseOverActiveTab(fx, fy)) {
            GuiScreen tab = GuiOverlayManager.getActiveTab();
            if (tab != null && tab.isActive()) {
                tip = tab.findTooltipAt(fx, fy);
            }
        }

        if ((tip == null || tip.isBlank())
                && currentScreen != null
                && currentScreen.isActive()
                && currentScreen.isMouseOverVisible(fx, fy)) {
            tip = currentScreen.findTooltipAt(fx, fy);
        }

        if (tip == null || tip.isBlank()) {
            for (GuiScreen s : persistentScreens.values()) {
                if (s == null || !s.isActive()) continue;
                if (!s.isMouseOverVisible(fx, fy)) continue;

                String t2 = s.findTooltipAt(fx, fy);
                if (t2 != null && !t2.isBlank()) {
                    tip = t2;
                    break;
                }
            }
        }

        if (tip == null || tip.isBlank()) {
            GuiTooltip.hide();
            return;
        }

        GuiTooltip.show((int) fx, (int) fy, tip);
    }

    public static void render() {
        ensureTimebarPersistent();

        if (currentScreen != null) currentScreen.render();
        for (GuiScreen s : persistentScreens.values()) s.render();

        GuiOverlayManager.render();
        GuiPopupManager.render();
    }

    public static void renderNanoVG() {

        ensureTimebarPersistent();

        glViewport(0, 0, windowWidth, windowHeight);

        glDisable(GL_DEPTH_TEST);
        glDisable(GL_CULL_FACE);

        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        NanoVGRenderer.beginFrame(windowWidth, windowHeight);

        if (currentScreen != null) currentScreen.renderNanoVG();
        for (GuiScreen s : persistentScreens.values()) s.renderNanoVG();

        GuiOverlayManager.renderNanoVG();
        EventGuiController.renderMinimizedBarNanoVG();
        GuiPopupManager.renderNanoVG();

        NanoVGRenderer.endFrame();
    }

    public static void renderTopmostTooltipsNanoVG() {

        glViewport(0, 0, windowWidth, windowHeight);

        glDisable(GL_DEPTH_TEST);
        glDisable(GL_CULL_FACE);

        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        NanoVGRenderer.beginFrame(windowWidth, windowHeight);

        GuiTooltip.renderNanoVG();

        NanoVGRenderer.endFrame();
    }

    public static void close() {
        stopConstructionModeIfLeavingBuildings(null);

        if (GuiPopupManager.hasPopup()) {
            GuiPopupManager.closeTopPopup();
            return;
        }

        if (currentScreen != null) {
            currentScreen.onClose();
            currentScreen = null;
            currentScreenId = null;
        }

        GuiOverlayManager.closeTab();
        GuiTooltip.hide();
    }

    public static void init() { loadAll(); }

    public static void openPersistent(String screenId) {
        if (persistentScreens.containsKey(screenId)) return;

        Path file = GUI_FILES.get(screenId);
        if (file == null) {
            System.err.println("[GUI] Unknown persistent GUI: " + screenId);
            return;
        }

        GuiScreen s = GuiParser.parse(file);
        s.onOpen();
        persistentScreens.put(screenId, s);
    }

    public static void closePersistent(String screenId) {
        GuiScreen s = persistentScreens.remove(screenId);
        if (s != null) s.onClose();
    }

    public static void closeAll() {
        stopConstructionModeIfLeavingBuildings(null);

        GuiPopupManager.closeAll();

        if (currentScreen != null) {
            currentScreen.onClose();
            currentScreen = null;
            currentScreenId = null;
        }

        for (GuiScreen s : persistentScreens.values()) s.onClose();
        persistentScreens.clear();

        GuiOverlayManager.closeTab();
        GuiTooltip.hide();
    }

    public static GuiScreen getCurrentScreen() { return currentScreen; }
    public static String getCurrentScreenId() { return currentScreenId; }
    public static GuiScreen getPersistent(String id) { return persistentScreens.get(id); }

    public static double[] toFramebufferCoords(long window, double x, double y) {
        if (window == 0) return new double[]{x, y};

        int[] ww = new int[1];
        int[] wh = new int[1];
        int[] fw = new int[1];
        int[] fh = new int[1];

        GLFW.glfwGetWindowSize(window, ww, wh);
        GLFW.glfwGetFramebufferSize(window, fw, fh);

        int winW = Math.max(1, ww[0]);
        int winH = Math.max(1, wh[0]);
        int fbW  = Math.max(1, fw[0]);
        int fbH  = Math.max(1, fh[0]);

        double sx = x * (fbW / (double) winW);
        double sy = y * (fbH / (double) winH);

        return new double[]{sx, sy};
    }

    public static boolean isMouseOverGui(long window, double windowX, double windowY) {
        double[] fb = toFramebufferCoords(window, windowX, windowY);
        return isMouseOverGuiFramebuffer(fb[0], fb[1]);
    }

    public static boolean isMouseOverGuiFramebuffer(double mx, double my) {

        if (GuiPopupManager.hasPopup() && GuiPopupManager.isMouseOverTopPopup(mx, my)) return true;
        if (GuiOverlayManager.hasActiveTab() && GuiOverlayManager.isMouseOverActiveTab(mx, my)) return true;

        if (currentScreen != null && currentScreen.isMouseOverVisible(mx, my)) return true;

        for (GuiScreen s : persistentScreens.values()) {
            if (s != null && s.isActive() && s.isMouseOverVisible(mx, my)) return true;
        }

        return false;
    }

    public static boolean isMouseOverGui(double mx, double my, double legacy) {
        return isMouseOverGuiFramebuffer(mx, my);
    }

    public static boolean isAnyGuiTooltipVisible() {
        return GuiTooltip.isVisible();
    }

    public static void setWindowSize(int w, int h) { resize(w, h); }

    public static void resize(int w, int h) {
        windowWidth = Math.max(1, w);
        windowHeight = Math.max(1, h);

        if (currentScreen != null) currentScreen.forceLayoutResolve();
        for (GuiScreen s : persistentScreens.values()) s.forceLayoutResolve();

        if (GuiOverlayManager.hasActiveTab() && GuiOverlayManager.getActiveTab() != null) {
            GuiOverlayManager.getActiveTab().forceLayoutResolve();
        }

        if (GuiPopupManager.hasPopup() && GuiPopupManager.getTopPopup() != null) {
            GuiPopupManager.getTopPopup().forceLayoutResolve();
        }
    }

    public static int getWindowWidth() { return windowWidth; }
    public static int getWindowHeight() { return windowHeight; }
}