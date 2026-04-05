// file: src/main/java/fr/example/events/gui/EventGuiController.java
package fr.example.events.gui;

import fr.example.events.Event;
import fr.example.events.EventExecutor;
import fr.example.gui.GuiContext;
import fr.example.gui.GuiManager;
import fr.example.gui.GuiOverlayManager;
import fr.example.gui.GuiPopupManager;
import fr.example.gui.tooltip.EventOptionTooltipBuilder;
import fr.example.ui.NanoVGRenderer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.nanovg.NVGColor;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.lwjgl.nanovg.NanoVG.*;

public final class EventGuiController {

    private static final Path EVENT_POPUP_FILE =
            Paths.get("resources_ldn", "gui", "event_popup.gui");

    private static final String EVENT_POPUP_PREFIX = "event_popup.";

    private static Event current;

    private static boolean openedAsPopup = true;

    private static final List<Event> MINIMIZED = new ArrayList<>();

    private static boolean barPressed = false;
    private static int pressedIndex = -1;

    private EventGuiController() {}

    public static void open(Event event) {
        if (event == null) return;

        current = event;

        Map<String, String> ctx = new LinkedHashMap<>();
        ctx.put("event_title", event.getId());

        int optionCount = event.getOptions() == null ? 0 : event.getOptions().size();
        if (optionCount > 4) optionCount = 4;

        for (int i = 0; i < optionCount; i++) {
            var opt = event.getOptions().get(i);

            String name = (opt == null || opt.getName() == null || opt.getName().isBlank())
                    ? ("option_" + i)
                    : opt.getName();

            String tip = (opt == null) ? "" : EventOptionTooltipBuilder.build(opt);

            ctx.put("event.option_" + i + ".name", name);
            ctx.put("event.option_" + i + ".tooltip", tip == null ? "" : tip);
        }

        openedAsPopup = true;

        String popupId = EVENT_POPUP_PREFIX + event.getId();
        GuiPopupManager.openPopup(popupId, EVENT_POPUP_FILE, ctx);

        System.out.println("[EVENT][GUI] open popup id=" + popupId + " options=" + optionCount);

        System.out.println("[EVENT][DEBUG] id=" + event.getId()
                + " options.size=" + (event.getOptions() == null ? -1 : event.getOptions().size()));

        if (event.getOptions() != null) {
            for (int i = 0; i < event.getOptions().size(); i++) {
                var opt = event.getOptions().get(i);
                System.out.println("[EVENT][DEBUG] option[" + i + "] name="
                        + (opt == null ? "null" : opt.getName()));
            }
        }
    }

    public static void update() {
        // no-op
    }

    public static void minimize() {
        System.out.println("[EVENT][MIN] minimize() called current="
                + (current == null ? "null" : current.getId())
                + " openedAsPopup=" + openedAsPopup
                + " popups=" + GuiPopupManager.hasPopup());

        if (current == null) return;

        MINIMIZED.removeIf(e -> e != null && e.getId().equals(current.getId()));
        MINIMIZED.add(current);

        if (openedAsPopup) {
            closeTopEventPopupIfPresent();
        } else {
            GuiOverlayManager.closeTab();
        }

        current = null;
    }

    public static void pickOption(String idx) {
        if (current == null) return;
        if (idx == null || idx.isBlank()) return;

        int i;
        try {
            i = Integer.parseInt(idx.trim());
        } catch (Exception e) {
            return;
        }

        if (i < 0 || i >= current.getOptions().size()) return;

        EventExecutor.execute(current.getOptions().get(i).getEffects());
        close();
    }

    public static void close() {
        if (current == null) return;

        if (openedAsPopup) {
            closeTopEventPopupIfPresent();
        } else {
            GuiOverlayManager.closeTab();
        }

        current = null;
    }

    public static boolean hasOpenEvent() {
        return current != null;
    }

    public static boolean isEventPopup(String popupId) {
        return popupId != null && popupId.startsWith(EVENT_POPUP_PREFIX);
    }

    private static void closeTopEventPopupIfPresent() {
        if (!GuiPopupManager.hasPopup()) return;

        String topId = GuiPopupManager.getTopPopupId();
        if (isEventPopup(topId)) {
            GuiManager.closeTopPopup();
        } else {
            System.out.println("[EVENT][GUI] close requested but top popup is not event popup: " + topId);
        }
    }

    public static void updateMinimizedBar(long window) {
        if (window == 0) return;
        if (MINIMIZED.isEmpty()) return;

        double[] cx = new double[1];
        double[] cy = new double[1];
        GLFW.glfwGetCursorPos(window, cx, cy);
        double[] fb = GuiManager.toFramebufferCoords(window, cx[0], cy[0]);
        double mx = fb[0];
        double my = fb[1];

        boolean down = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;

        int hit = hitTestMinibar(mx, my);

        if (!down) {
            if (barPressed) {
                int releaseHit = hitTestMinibar(mx, my);
                if (pressedIndex >= 0 && pressedIndex == releaseHit) {
                    Event e = safeGetMinimized(pressedIndex);
                    if (e != null) {
                        MINIMIZED.remove(pressedIndex);
                        open(e);
                    }
                }
            }
            barPressed = false;
            pressedIndex = -1;
            return;
        }

        if (!barPressed && hit >= 0 && !GuiContext.isMouseConsumed()) {
            barPressed = true;
            pressedIndex = hit;
            GuiContext.consumeMouse();
        } else if (barPressed) {
            GuiContext.consumeMouse();
        }
    }

    private static Event safeGetMinimized(int idx) {
        if (idx < 0 || idx >= MINIMIZED.size()) return null;
        return MINIMIZED.get(idx);
    }

    public static void renderMinimizedBarNanoVG() {
        if (MINIMIZED.isEmpty()) return;

        long vg = NanoVGRenderer.getContext();
        if (vg == 0) return;

        int wWin = GuiManager.getWindowWidth();
        int hWin = GuiManager.getWindowHeight();

        final int marginLeft = 12;
        final int marginBottom = 12;

        final int itemW = Math.min(360, wWin - 24);
        final int itemH = 34;
        final int gap = 6;

        for (int i = 0; i < MINIMIZED.size(); i++) {
            int x = marginLeft;
            int y = hWin - marginBottom - itemH - i * (itemH + gap);

            Event e = MINIMIZED.get(i);
            if (e == null) continue;

            String title = e.getId();

            NanoVGRenderer.drawPanel(x, y, itemW, itemH, 0.85f);

            nvgSave(vg);
            nvgResetScissor(vg);
            nvgScissor(vg, x, y, itemW, itemH);

            NVGColor white = NVGColor.calloc();
            nvgRGBAf(1f, 1f, 1f, 1f, white);
            nvgFillColor(vg, white);

            nvgFontSize(vg, 16f);
            nvgTextAlign(vg, NVG_ALIGN_MIDDLE | NVG_ALIGN_LEFT);
            nvgText(vg, x + 10, y + itemH * 0.5f, title);

            nvgRestore(vg);
            white.free();
        }
    }

    private static int hitTestMinibar(double mx, double my) {
        int wWin = GuiManager.getWindowWidth();
        int hWin = GuiManager.getWindowHeight();

        final int marginLeft = 12;
        final int marginBottom = 12;

        final int itemW = Math.min(360, wWin - 24);
        final int itemH = 34;
        final int gap = 6;

        for (int i = 0; i < MINIMIZED.size(); i++) {
            int x = marginLeft;
            int y = hWin - marginBottom - itemH - i * (itemH + gap);

            if (mx >= x && mx <= (x + itemW) && my >= y && my <= (y + itemH)) {
                return i;
            }
        }
        return -1;
    }
}