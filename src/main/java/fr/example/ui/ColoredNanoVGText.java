package fr.example.ui;

import fr.example.gui.elements.GuiElement;
import fr.example.translations.TranslationManager;
import org.lwjgl.nanovg.NVGColor;

import java.util.List;

import static org.lwjgl.nanovg.NanoVG.*;

/**
 * ColoredNanoVGText — rendu NanoVG avec codes §X ... §!
 *
 * ✅ Accepte textPosition sous plusieurs formes :
 * - GuiElement.Anchor
 * - Enum PositionText
 * - null => CENTER
 *
 * ✅ IMPORTANT :
 * - traduction dynamique au moment du draw
 * - puis parse des segments colorés
 *
 * On s'aligne via le nom (CENTER / LEFT / RIGHT + TOP/BOTTOM).
 */
public final class ColoredNanoVGText {

    private static final NVGColor COLOR = NVGColor.calloc();

    private ColoredNanoVGText() {}

    public static void drawPositionButtonText(
            long vg,
            String text,
            int x,
            int y,
            int w,
            int h,
            int fontSize,
            Object textPosition
    ) {
        if (text == null || text.isBlank()) return;
        if (vg == 0L) return;

        // ✅ Traduction live au moment du rendu
        text = TranslationManager.trAuto(text);
        if (text == null || text.isBlank()) return;

        List<ColoredText.Segment> segs = ColoredText.parse(text);

        nvgFontSize(vg, fontSize);

        Align a = computeAlign(textPosition);
        nvgTextAlign(vg, a.hAlign | a.vAlign);

        float totalW = measureTotalWidth(vg, segs);

        float startX;
        if ((a.hAlign & NVG_ALIGN_CENTER) != 0) {
            startX = x + w / 2f - totalW / 2f;
        } else if ((a.hAlign & NVG_ALIGN_RIGHT) != 0) {
            startX = x + w - totalW;
        } else {
            startX = x;
        }

        float startY;
        if ((a.vAlign & NVG_ALIGN_TOP) != 0) {
            startY = y;
        } else if ((a.vAlign & NVG_ALIGN_BOTTOM) != 0) {
            startY = y + h;
        } else {
            startY = y + h / 2f;
        }

        float cx = startX;

        for (ColoredText.Segment s : segs) {
            if (s.text == null || s.text.isEmpty()) continue;

            setNVGColor(s.argb);
            nvgFillColor(vg, COLOR);

            nvgText(vg, cx, startY, s.text);

            cx += measureWidth(vg, s.text);
        }

        // reset blanc
        setNVGColor(0xFFFFFFFF);
        nvgFillColor(vg, COLOR);
    }

    // =================================================
    // ALIGN
    // =================================================
    private static final class Align {
        final int hAlign;
        final int vAlign;

        Align(int hAlign, int vAlign) {
            this.hAlign = hAlign;
            this.vAlign = vAlign;
        }
    }

    private static Align computeAlign(Object pos) {
        int h = NVG_ALIGN_CENTER;
        int v = NVG_ALIGN_MIDDLE;

        if (pos == null) {
            return new Align(h, v);
        }

        if (pos instanceof GuiElement.Anchor a) {
            return switch (a) {
                case LEFT_TOP -> new Align(NVG_ALIGN_LEFT, NVG_ALIGN_TOP);
                case RIGHT_TOP -> new Align(NVG_ALIGN_RIGHT, NVG_ALIGN_TOP);
                case LEFT_BOTTOM -> new Align(NVG_ALIGN_LEFT, NVG_ALIGN_BOTTOM);
                case RIGHT_BOTTOM -> new Align(NVG_ALIGN_RIGHT, NVG_ALIGN_BOTTOM);
                default -> new Align(NVG_ALIGN_CENTER, NVG_ALIGN_MIDDLE);
            };
        }

        if (pos instanceof Enum<?> e) {
            String name = e.name().toUpperCase();

            if (name.contains("LEFT")) h = NVG_ALIGN_LEFT;
            if (name.contains("RIGHT")) h = NVG_ALIGN_RIGHT;
            if (name.contains("CENTER")) h = NVG_ALIGN_CENTER;

            if (name.contains("TOP")) v = NVG_ALIGN_TOP;
            if (name.contains("BOTTOM")) v = NVG_ALIGN_BOTTOM;
            if (name.contains("MIDDLE")) v = NVG_ALIGN_MIDDLE;

            return new Align(h, v);
        }

        return new Align(h, v);
    }

    // =================================================
    // MEASURE
    // =================================================
    private static float measureTotalWidth(long vg, List<ColoredText.Segment> segs) {
        float sum = 0f;
        for (ColoredText.Segment s : segs) {
            if (s.text == null || s.text.isEmpty()) continue;
            sum += measureWidth(vg, s.text);
        }
        return sum;
    }

    private static float measureWidth(long vg, String s) {
        if (s == null || s.isEmpty()) return 0f;

        float[] bounds = new float[4];
        nvgTextBounds(vg, 0, 0, s, bounds);
        return Math.max(0f, bounds[2] - bounds[0]);
    }

    // =================================================
    // COLOR
    // =================================================
    private static void setNVGColor(int argb) {
        float a = ((argb >> 24) & 0xFF) / 255f;
        float r = ((argb >> 16) & 0xFF) / 255f;
        float g = ((argb >> 8) & 0xFF) / 255f;
        float b = (argb & 0xFF) / 255f;

        COLOR.r(r);
        COLOR.g(g);
        COLOR.b(b);
        COLOR.a(a);
    }
}