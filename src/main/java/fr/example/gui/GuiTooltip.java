package fr.example.gui;

import fr.example.translations.TranslationManager;
import fr.example.ui.NanoVGRenderer;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * GuiTooltip — COS WM
 *
 * ✅ Support:
 * - "&key" n'importe où dans le texte (HOI4-like)
 * - valeurs YML peuvent contenir des @bindings
 * - texte direct peut contenir des @bindings
 */
public final class GuiTooltip {

    private static boolean visible = false;
    private static int x;
    private static int y;
    private static String text;
    private static int size = 14;

    private static final Pattern AMP_KEY =
            Pattern.compile("&([a-zA-Z0-9_\\.]+)");

    private GuiTooltip() {}

    public static void show(int mx, int my, String t) {
        if (t == null || t.isBlank()) return;

        x = mx + 12;
        y = my + 12;
        text = t;
        visible = true;
    }

    public static void hide() {
        visible = false;
        text = null;
    }

    public static void render() {
        // legacy
    }

    public static void renderNanoVG() {

        if (!visible || text == null || text.isBlank()) return;

        String resolved = resolveTooltipText(text);
        if (resolved == null || resolved.isBlank()) return;

        float pad = 8f;
        float w = 340f;

        String[] lines = resolved.split("\n", -1);
        int n = Math.max(1, lines.length);
        float lineH = size + 4f;
        float h = pad * 2f + n * lineH;

        int winW = GuiManager.getWindowWidth();
        int winH = GuiManager.getWindowHeight();

        float px = x;
        float py = y;

        if (px + w > winW - 4) px = Math.max(4, winW - 4 - w);
        if (py + h > winH - 4) py = Math.max(4, winH - 4 - h);

        NanoVGRenderer.drawPanel((int) px, (int) py, w, h, 0.82f);

        float tx = px + pad;
        float ty = py + pad;

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i] == null ? "" : lines[i];
            NanoVGRenderer.drawTextAligned(
                    (int) tx,
                    (int) (ty + i * lineH),
                    line,
                    size,
                    NanoVGRenderer.ALIGN_LEFT_TOP
            );
        }
    }

    protected String tooltip;

    public static boolean isVisible() { return visible; }
    public static String getText() { return text; }
    public String getTooltip() { return tooltip; }

    private static String resolveTooltipText(String raw) {
        if (raw == null) return null;

        String cur = raw.trim();
        if (cur.isEmpty()) return null;

        for (int guard = 0; guard < 6; guard++) {
            if (cur.startsWith("@") && cur.indexOf(' ') < 0) {
                String k = cur.substring(1).trim();
                if (k.isEmpty()) break;
                String v = GuiContext.getResolved(k);
                if (v == null || v.isBlank()) break;
                cur = v.trim();
                continue;
            }
            break;
        }

        cur = replaceAmpKeys(cur);
        cur = GuiContext.resolveInlineBindings(cur);
        cur = GuiContext.resolve(cur);
        cur = TranslationManager.trAuto(cur);

        return cur;
    }

    private static String replaceAmpKeys(String in) {
        if (in == null || in.indexOf('&') < 0) return in;

        Matcher m = AMP_KEY.matcher(in);
        StringBuffer sb = new StringBuffer();

        while (m.find()) {
            String key = m.group(1);
            String rep;

            if (key == null || key.isBlank()) {
                rep = "";
            } else {
                rep = TranslationManager.trAuto("$" + key.trim());
                if (rep == null) rep = "";
            }

            m.appendReplacement(sb, Matcher.quoteReplacement(rep));
        }

        m.appendTail(sb);
        return sb.toString();
    }
}