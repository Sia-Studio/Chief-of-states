// file: src/main/java/fr/example/gui/elements/GuiPartyColor.java
package fr.example.gui.elements;

import fr.example.gui.GuiContext;
import fr.example.parties.Party;
import fr.example.parties.PartyRegistry;
import fr.example.ui.NanoVGRenderer;
import org.lwjgl.nanovg.NVGColor;

import static org.lwjgl.nanovg.NanoVG.*;

public final class GuiPartyColor extends GuiElement {

    private static final NVGColor COLOR = NVGColor.calloc();

    public GuiPartyColor(String id) {
        super(id);
        setWidth(16);
        setHeight(16);
    }

    @Override
    public void renderNanoVG() {

        if (!visible) return;

        String fullKey = this.id;
        if (fullKey == null || fullKey.isBlank()) return;

        int index = extractIndex(fullKey);
        if (index < 0) {
            System.out.println("[PARTY_COLOR] INVALID INDEX key=" + fullKey);
            return;
        }

        String base = extractListBase(fullKey);
        if (base == null || base.isBlank()) {
            System.out.println("[PARTY_COLOR] INVALID BASE key=" + fullKey);
            return;
        }

        // 1) priorité à la couleur injectée dans GuiContext
        String hex = GuiContext.get(base + index + ".color");

        // 2) fallback via party id -> registry
        if (hex == null || hex.isBlank()) {
            String partyId = GuiContext.get(base + index + ".id");

            if (partyId == null || partyId.isBlank()) {
                System.out.println("[PARTY_COLOR] partyId NULL base=" + base + " index=" + index);
                return;
            }

            Party party = PartyRegistry.get(partyId.trim());
            if (party == null) {
                System.out.println("[PARTY_COLOR] party NULL id=" + partyId);
                return;
            }

            hex = party.getColor();
        }

        float[] rgb = parseColor(hex);

        long vg = NanoVGRenderer.getContext();

        nvgRGBAf(rgb[0], rgb[1], rgb[2], 1.0f, COLOR);

        nvgBeginPath(vg);
        nvgRect(vg, finalX, finalY, width, height);
        nvgFillColor(vg, COLOR);
        nvgFill(vg);

        // contour noir
        nvgStrokeColor(vg, nvgRGBAf(0f, 0f, 0f, 1f, COLOR));
        nvgStrokeWidth(vg, 1f);
        nvgStroke(vg);
    }

    @Override
    public void render() {}

    @Override
    public void update(long window) {}

    // =================================================
    // EXTRACTION INDEX
    // =================================================
    private static int extractIndex(String key) {
        try {
            String[] parts = key.split("\\.");

            for (int i = 0; i < parts.length - 1; i++) {
                if ("legal".equals(parts[i]) || "illegal".equals(parts[i])) {
                    return Integer.parseInt(parts[i + 1]);
                }
            }
        } catch (Exception ignored) {}

        return -1;
    }

    // =================================================
    // EXTRACTION BASE DYNAMIQUE
    // Ex:
    // - politics.legal.0.color       -> politics.legal.
    // - diplo.politics.legal.0.color -> diplo.politics.legal.
    // =================================================
    private static String extractListBase(String key) {
        try {
            String[] parts = key.split("\\.");

            for (int i = 0; i < parts.length - 1; i++) {
                if ("legal".equals(parts[i]) || "illegal".equals(parts[i])) {
                    StringBuilder sb = new StringBuilder();
                    for (int j = 0; j <= i; j++) {
                        if (j > 0) sb.append('.');
                        sb.append(parts[j]);
                    }
                    sb.append('.');
                    return sb.toString();
                }
            }
        } catch (Exception ignored) {}

        return null;
    }

    // =================================================
    // PARSER COULEUR
    // Supporte:
    // - #RRGGBB
    // - RRGGBB
    // - #AARRGGBB
    // - AARRGGBB
    // =================================================
    private static float[] parseColor(String hex) {

        if (hex == null || hex.isBlank()) {
            return new float[]{1f, 0f, 1f};
        }

        String s = hex.trim();

        if (s.startsWith("#")) {
            s = s.substring(1);
        }

        if (s.length() == 8) {
            // ignore alpha si présent
            s = s.substring(2);
        }

        if (s.length() != 6) {
            return new float[]{1f, 0f, 1f};
        }

        try {
            int r = Integer.parseInt(s.substring(0, 2), 16);
            int g = Integer.parseInt(s.substring(2, 4), 16);
            int b = Integer.parseInt(s.substring(4, 6), 16);

            return new float[]{
                    r / 255f,
                    g / 255f,
                    b / 255f
            };

        } catch (Exception e) {
            return new float[]{1f, 0f, 1f};
        }
    }
}