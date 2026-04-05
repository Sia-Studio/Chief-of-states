package fr.example.gui;

import fr.example.gui.parser.GuiParser;

import java.nio.file.Path;

public final class GuiOverlayManager {

    private static GuiScreen activeTab;
    private static GuiScreen parentScreen;
    private static String activeTabId;

    private GuiOverlayManager() {}

    // =================================================
    // OPEN TAB
    // =================================================
    public static void openTab(
            GuiScreen parent,
            String tabId,
            Path guiFile
    ) {
        if (parent == null || tabId == null || tabId.isBlank() || guiFile == null) return;

        // ✅ IMPORTANT : pour decisions_list on veut pouvoir "refresh"
        // (ne pas faire toggle-close si on re-click une autre catégorie)
        closeTab();

        GuiScreen parsed = GuiParser.parse(guiFile);
        if (parsed == null) return;

        // ✅ FIX CRITIQUE : activer le tab (sinon isActive=false)
        parsed.setActive(true);

        parsed.setBlocksMapInput(true);
        parsed.onOpen();

        activeTab = parsed;
        parentScreen = parent;
        activeTabId = tabId;

        System.out.println("[GUI][TAB] Open tab = " + tabId);
    }

    // =================================================
    // CLOSE TAB
    // =================================================
    public static void closeTab() {
        if (activeTab != null) {
            try {
                activeTab.onClose();
            } catch (Exception ignored) {}
        }
        activeTab = null;
        parentScreen = null;
        activeTabId = null;
    }

    // =================================================
    // ACCESS
    // =================================================
    public static boolean hasActiveTab() {
        return activeTab != null;
    }

    public static String getActiveTabId() {
        return activeTabId;
    }

    public static GuiScreen getActiveTab() {
        return activeTab;
    }

    public static boolean isMouseOverActiveTab(double mx, double my) {
        return activeTab != null
                && activeTab.isActive()
                && activeTab.isMouseOverInteractive(mx, my);
    }

    // =================================================
    // UPDATE / RENDER
    // =================================================
    public static void update(long window) {

        if (activeTab == null) return;

        // si le parent n'est plus actif → on ferme
        if (parentScreen == null || !parentScreen.isActive()) {
            closeTab();
            return;
        }

        // ✅ certains écrans tab peuvent perdre active si reset ailleurs
        if (!activeTab.isActive()) {
            activeTab.setActive(true);
        }

        activeTab.update(window);
    }

    public static void render() {
        if (activeTab != null && activeTab.isActive()) {
            activeTab.render();
        }
    }

    public static void renderNanoVG() {
        if (activeTab != null && activeTab.isActive()) {
            activeTab.renderNanoVG();
        }
    }
}
