// file: src/main/java/fr/example/gui/elements/GuiText.java
package fr.example.gui.elements;

import fr.example.gui.GuiContext;
import fr.example.translations.TranslationManager;
import fr.example.ui.NanoVGRenderer;

import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.nanovg.NanoVG.*;

/**
 * Texte GUI robuste.
 *
 * - Compatible GuiParser
 * - Supporte @bindings
 * - Supporte traductions (AUTO + "$key")
 * - Supporte couleurs §X ... §! (via NanoVGRenderer)
 * - ✅ Supporte max_width : wrap auto si dépassement
 *
 * ✅ IMPORTANT : le texte UI se dessine en renderNanoVG()
 */
public class GuiText extends GuiElement {

    private String value;
    private int size = 16;

    /**
     * ✅ Largeur max en px pour le wrapping.
     * 0 = désactivé (comportement actuel).
     */
    private int maxWidth = 0;

    private boolean loggedOnce = false;

    public GuiText(String id) {
        super(id);
    }

    public void setText(String text) {
        setValue(text);
    }

    public void setValue(String value) {
        this.value = value;
        loggedOnce = false;
    }

    public void setSize(int size) {
        this.size = Math.max(8, size);
    }

    public int getSize() {
        return size;
    }

    public String getValue() {
        return value;
    }

    // =================================================
    // ✅ MAX WIDTH API
    // =================================================
    public void setMaxWidth(int w) {
        this.maxWidth = Math.max(0, w);
    }

    public int getMaxWidth() {
        return maxWidth;
    }

    /**
     * ⚠️ Ne plus dessiner le texte ici (phase OpenGL textures).
     * Le texte est NanoVG -> rendu dans renderNanoVG().
     */
    @Override
    public void render() {
        // volontairement vide
    }

    @Override
    public void renderNanoVG() {

        if (!visible || value == null) return;

        // 1) resolve @key (full replace)
        String resolved = GuiContext.resolve(value);

        // 2) ✅ resolve inline @key encore présents (ex: YML contient "@stability")
        resolved = GuiContext.resolveInlineBindings(resolved);

        if (resolved == null) return;

        // si ça contient ENCORE '@', on log mais on ne bloque plus tout
        if (resolved.contains("@")) {
            if (!loggedOnce && GuiContext.isDebugGuiEnabled()) {
                System.err.println("[GUI][TEXT] valeur partiellement non résolue : raw=" + value + " resolved=" + resolved);
                loggedOnce = true;
            }
            // on continue : on affiche quand même (sinon UI disparaît)
        }

        // traduction auto
        resolved = TranslationManager.trAuto(resolved);
        if (resolved == null || resolved.isBlank()) return;

        float lineH = (float) size + 4f;
        float baseX = finalX;
        float baseY = finalY;

        // =================================================
        // ✅ MULTI-LIGNES : split par \n + wrap optionnel
        // =================================================
        String[] paragraphs = resolved.split("\n", -1);

        List<String> finalLines = new ArrayList<>();

        int wrapW = (maxWidth > 0 ? maxWidth : 0);
        for (String p : paragraphs) {
            if (p == null) p = "";

            if (wrapW > 0) {
                finalLines.addAll(wrapParagraph(p, wrapW, size));
            } else {
                finalLines.add(p);
            }
        }

        for (int i = 0; i < finalLines.size(); i++) {
            String line = finalLines.get(i);
            if (line == null) line = "";

            NanoVGRenderer.drawText(
                    baseX,
                    baseY + i * lineH,
                    line,
                    size
            );
        }
    }

    // =================================================
    // WRAP
    // =================================================
    private static List<String> wrapParagraph(String text, int maxW, int fontSize) {
        List<String> out = new ArrayList<>();
        if (text == null) {
            out.add("");
            return out;
        }

        String trimmed = text;
        if (trimmed.isEmpty()) {
            out.add("");
            return out;
        }

        // split words (simple)
        String[] words = trimmed.split(" ");
        StringBuilder line = new StringBuilder();

        for (String w : words) {
            if (w == null) w = "";

            if (line.length() == 0) {
                // ligne vide -> tente de mettre le mot
                if (fits(w, maxW, fontSize)) {
                    line.append(w);
                } else {
                    // mot trop long -> hard wrap par chars
                    hardWrapWord(out, w, maxW, fontSize);
                }
                continue;
            }

            String candidate = line + " " + w;
            if (fits(candidate, maxW, fontSize)) {
                line.append(" ").append(w);
            } else {
                // push current line
                out.add(line.toString());
                line.setLength(0);

                // start new line with word
                if (fits(w, maxW, fontSize)) {
                    line.append(w);
                } else {
                    hardWrapWord(out, w, maxW, fontSize);
                }
            }
        }

        if (line.length() > 0) {
            out.add(line.toString());
        }

        return out;
    }

    private static void hardWrapWord(List<String> out, String w, int maxW, int fontSize) {
        if (w == null) {
            out.add("");
            return;
        }
        String rest = w;

        while (!rest.isEmpty()) {
            int cut = bestCutIndex(rest, maxW, fontSize);
            if (cut <= 0) cut = Math.min(1, rest.length());

            String part = rest.substring(0, cut);
            out.add(part);

            rest = rest.substring(cut);
        }
    }

    private static int bestCutIndex(String s, int maxW, int fontSize) {
        // essaie de trouver le plus grand prefix qui rentre
        int lo = 1;
        int hi = s.length();
        int best = 0;

        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            String sub = s.substring(0, mid);
            if (fits(sub, maxW, fontSize)) {
                best = mid;
                lo = mid + 1;
            } else {
                hi = mid - 1;
            }
        }
        return best;
    }

    private static boolean fits(String s, int maxW, int fontSize) {
        float w = measureWidth(s, fontSize);
        if (w <= 0f) {
            // fallback heuristique si la mesure NanoVG renvoie 0
            float approx = (s != null ? s.length() : 0) * (fontSize * 0.6f);
            return approx <= maxW;
        }
        return w <= maxW;
    }

    private static float measureWidth(String raw, int fontSize) {
        if (raw == null) return 0f;

        // on retire les codes couleur §X / §! pour la mesure
        String s = stripColorCodes(raw);

        long vg = NanoVGRenderer.getContext();
        if (vg == 0L) return 0f;

        try {
            nvgFontSize(vg, fontSize);

            float[] bounds = new float[4];
            // width ≈ bounds[2] - bounds[0]
            nvgTextBounds(vg, 0f, 0f, s, bounds);
            return Math.max(0f, bounds[2] - bounds[0]);
        } catch (Throwable t) {
            return 0f;
        }
    }

    private static String stripColorCodes(String s) {
        if (s == null || s.isEmpty()) return s;

        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '§') {
                // skip '§' and next char if exists
                if (i + 1 < s.length()) i++;
                continue;
            }
            out.append(c);
        }
        return out.toString();
    }
}