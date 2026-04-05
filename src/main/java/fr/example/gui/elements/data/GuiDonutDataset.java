package fr.example.gui.elements.data;

import java.util.ArrayList;
import java.util.List;

public final class GuiDonutDataset {

    public static final class Slice {
        public final String id;
        public final float value; // NORMALISÉ (0..100)
        public final int color;   // ARGB

        public Slice(String id, float value, int color) {
            this.id = id;
            this.value = value;
            this.color = color;
        }
    }

    private final List<Slice> slices = new ArrayList<>();
    private float rawTotal = 0f;

    public GuiDonutDataset(List<Slice> rawSlices) {

        if (rawSlices == null || rawSlices.isEmpty()) {
            return;
        }

        for (Slice s : rawSlices) {
            if (s != null && s.value > 0f) {
                rawTotal += s.value;
            }
        }

        if (rawTotal <= 0f) return;

        for (Slice s : rawSlices) {
            if (s == null || s.value <= 0f) continue;

            float normalized =
                    (s.value / rawTotal) * 100f;

            slices.add(
                    new Slice(
                            s.id,
                            normalized,
                            s.color
                    )
            );
        }
    }

    public List<Slice> getSlices() {
        return slices;
    }

    public boolean isEmpty() {
        return slices.isEmpty();
    }

    public float getTotal() {
        float sum = 0f;
        for (Slice s : slices) {
            sum += s.value;
        }
        return sum;
    }

    public float getRawTotal() {
        return rawTotal;
    }
}
