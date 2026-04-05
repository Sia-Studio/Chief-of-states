// file: src/main/java/fr/example/ui/TextRenderer.java
package fr.example.ui;

import fr.example.translations.TranslationManager;

import static org.lwjgl.nanovg.NanoVG.*;

public final class TextRenderer {

    private static volatile boolean initialized = false;

    private TextRenderer() {}

    public static void init(String fontPath) {
        if (initialized) return;

        NanoVGRenderer.init();
        initialized = true;
    }

    private static void ensureInit() {
        if (!initialized) init(null);
    }

    public static void drawText(String text, float x, float y) {

        ensureInit();
        if (text == null || text.isEmpty()) return;

        // ✅ PATCH COS-WM
        text = TranslationManager.trAuto(text);
        if (text == null || text.isBlank()) return;

        long vg = NanoVGRenderer.getContext();
        if (vg == 0) return;

        NanoVGRenderer.drawText(x, y, text, 18f);
    }

    public static void drawPositionButtonText(
            String text,
            float x,
            float y,
            float w,
            float h,
            int fontSize,
            PositionText position
    ) {

        ensureInit();

        if (text == null || text.isBlank()) return;
        if (w <= 0 || h <= 0) return;
        if (position == null) position = PositionText.CENTER;

        // ✅ PATCH COS-WM
        text = TranslationManager.trAuto(text);
        if (text == null || text.isBlank()) return;

        float padding = 6f;

        float tx;
        float ty;

        switch (position) {

            case LEFT -> {
                tx = x + padding;
                ty = y + h / 2f;
                NanoVGRenderer.drawTextAligned(tx, ty, text, fontSize, NanoVGRenderer.ALIGN_LEFT_MIDDLE);
            }

            case RIGHT -> {
                tx = x + w - padding;
                ty = y + h / 2f;
                NanoVGRenderer.drawTextAligned(tx, ty, text, fontSize, NanoVGRenderer.ALIGN_RIGHT_MIDDLE);
            }

            case TOP -> {
                tx = x + w / 2f;
                ty = y + padding;
                NanoVGRenderer.drawTextAligned(tx, ty, text, fontSize, NanoVGRenderer.ALIGN_CENTER_TOP);
            }

            case BOTTOM -> {
                tx = x + w / 2f;
                ty = y + h - padding;
                NanoVGRenderer.drawTextAligned(tx, ty, text, fontSize, NanoVGRenderer.ALIGN_CENTER_BOTTOM);
            }

            case TOP_LEFT -> {
                tx = x + padding;
                ty = y + padding;
                NanoVGRenderer.drawTextAligned(tx, ty, text, fontSize, NanoVGRenderer.ALIGN_LEFT_TOP);
            }

            case TOP_RIGHT -> {
                tx = x + w - padding;
                ty = y + padding;
                NanoVGRenderer.drawTextAligned(tx, ty, text, fontSize, NanoVGRenderer.ALIGN_RIGHT_TOP);
            }

            case BOTTOM_LEFT -> {
                tx = x + padding;
                ty = y + h - padding;
                NanoVGRenderer.drawTextAligned(tx, ty, text, fontSize, NanoVGRenderer.ALIGN_LEFT_BOTTOM);
            }

            case BOTTOM_RIGHT -> {
                tx = x + w - padding;
                ty = y + padding;
                NanoVGRenderer.drawTextAligned(tx, ty, text, fontSize, NanoVGRenderer.ALIGN_RIGHT_BOTTOM);
            }

            default -> {
                tx = x + w / 2f;
                ty = y + h / 2f;
                NanoVGRenderer.drawTextAligned(tx, ty, text, fontSize, NanoVGRenderer.ALIGN_CENTER_MIDDLE);
            }
        }
    }

    public static void cleanup() {
        initialized = false;
    }

}