package fr.example.gui.render;

import fr.example.gui.GuiContext;
import fr.example.gui.elements.data.GuiDonutDataset;
import org.lwjgl.nanovg.NVGColor;

import static org.lwjgl.nanovg.NanoVG.*;

public final class GuiDonutRenderer {

    private GuiDonutRenderer() {}

    public static void render(
            long vg,
            String donutId,
            float cx,
            float cy,
            float radius,
            float thickness
    ) {
        System.out.println(
                "[GUI][DONUT][RENDER] id=" + donutId
                        + " cx=" + cx
                        + " cy=" + cy
                        + " r=" + radius
                        + " t=" + thickness
        );

        float startAngle = (float) Math.PI;
        float endAngle   = (float) (2 * Math.PI);
        float totalAngle = endAngle - startAngle;

        NVGColor color = NVGColor.calloc();

        // =========================
        // FOND BLANC
        // =========================
        nvgBeginPath(vg);
        nvgArc(vg, cx, cy, radius, startAngle, endAngle, NVG_CW);
        nvgStrokeWidth(vg, thickness);
        nvgStrokeColor(
                vg,
                nvgRGBA((byte) 255, (byte) 255, (byte) 255, (byte) 255, color)
        );
        nvgStroke(vg);

        // =========================
        // DATASET DEBUG
        // =========================
        GuiDonutDataset dataset =
                GuiContext.getDataset(donutId);

        if (dataset == null) {
            System.out.println(
                    "[GUI][DONUT][SKIP] dataset NULL for " + donutId
            );
            color.free();
            return;
        }

        if (dataset.isEmpty()) {
            System.out.println(
                    "[GUI][DONUT][SKIP] dataset EMPTY for " + donutId
            );
            color.free();
            return;
        }

        float total = dataset.getTotal();
        if (total <= 0f) {
            System.out.println(
                    "[GUI][DONUT][SKIP] dataset TOTAL=" + total
                            + " for " + donutId
            );
            color.free();
            return;
        }

        System.out.println(
                "[GUI][DONUT][DATA] slices="
                        + dataset.getSlices().size()
                        + " total=" + total
        );

        // =========================
        // SEGMENTS
        // =========================
        float angleCursor = startAngle;

        for (GuiDonutDataset.Slice slice : dataset.getSlices()) {

            if (slice.value <= 0f) continue;

            float sweep = (slice.value / total) * totalAngle;
            float nextAngle = angleCursor + sweep;

            int argb = slice.color;

            byte a = (byte) ((argb >> 24) & 0xFF);
            byte r = (byte) ((argb >> 16) & 0xFF);
            byte g = (byte) ((argb >> 8)  & 0xFF);
            byte b = (byte) ( argb        & 0xFF);

            System.out.println(
                    "[GUI][DONUT][SLICE] id=" + slice.id
                            + " value=" + slice.value
                            + " sweep=" + sweep
            );

            nvgBeginPath(vg);
            nvgArc(vg, cx, cy, radius, angleCursor, nextAngle, NVG_CW);
            nvgStrokeWidth(vg, thickness);
            nvgStrokeColor(vg, nvgRGBA(r, g, b, a, color));
            nvgStroke(vg);

            angleCursor = nextAngle;
        }

        color.free();
    }
}
