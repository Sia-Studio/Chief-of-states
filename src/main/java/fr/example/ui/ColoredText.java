package fr.example.ui;

import java.util.*;

/**
 * ColoredText — parser des codes couleur COS WM
 *
 * Syntaxe :
 * - §X = change couleur (X lettre)
 * - §! = reset -> blanc (défaut)
 *
 * Règle :
 * - lettre MAJUSCULE = foncé
 * - lettre minuscule = clair
 *
 * Exemple :
 * "§RLalala§! Bibibi"
 */
public final class ColoredText {

    public static final char MARK = '§';
    public static final char RESET = '!';

    public static final class Segment {
        public final String text;
        public final int argb; // 0xAARRGGBB

        public Segment(String text, int argb) {
            this.text = text;
            this.argb = argb;
        }
    }

    private static final int WHITE = 0xFFFFFFFF;

    private ColoredText() {}

    // =================================================
    // PARSE
    // =================================================
    public static List<Segment> parse(String input) {
        if (input == null || input.isEmpty()) {
            return List.of(new Segment("", WHITE));
        }

        List<Segment> out = new ArrayList<>();
        StringBuilder buf = new StringBuilder();

        int color = WHITE;

        for (int i = 0; i < input.length(); i++) {

            char c = input.charAt(i);

            if (c == MARK && i + 1 < input.length()) {

                char code = input.charAt(i + 1);

                // flush segment courant
                if (buf.length() > 0) {
                    out.add(new Segment(buf.toString(), color));
                    buf.setLength(0);
                }

                // reset
                if (code == RESET) {
                    color = WHITE;
                    i++; // consomme '!'
                    continue;
                }

                Integer rgb = baseRGB(Character.toUpperCase(code));

                if (rgb != null) {
                    // majuscule -> foncé ; minuscule -> clair
                    boolean lower = Character.isLowerCase(code);
                    int finalRgb = lower
                            ? lighten(rgb, 0.55f)   // clair
                            : darken(rgb, 0.80f);   // foncé
                    color = 0xFF000000 | (finalRgb & 0xFFFFFF);
                    i++; // consomme code
                    continue;
                }

                // code inconnu : on réinjecte littéralement "§x"
                buf.append(MARK).append(code);
                i++;
                continue;
            }

            buf.append(c);
        }

        if (buf.length() > 0) {
            out.add(new Segment(buf.toString(), color));
        }

        // évite liste vide
        if (out.isEmpty()) out.add(new Segment("", WHITE));

        return mergeAdjacent(out);
    }

    private static List<Segment> mergeAdjacent(List<Segment> in) {
        if (in.size() <= 1) return in;

        List<Segment> out = new ArrayList<>();
        Segment prev = null;

        for (Segment s : in) {
            if (s.text == null || s.text.isEmpty()) continue;

            if (prev != null && prev.argb == s.argb) {
                prev = new Segment(prev.text + s.text, prev.argb);
                out.set(out.size() - 1, prev);
            } else {
                prev = s;
                out.add(s);
            }
        }
        if (out.isEmpty()) out.add(new Segment("", WHITE));
        return out;
    }

    // =================================================
    // COLORS
    // =================================================
    /**
     * Base RGB (avant foncé/clair).
     * Les variantes maj/min sont dérivées.
     */
    private static Integer baseRGB(char codeUpper) {

        return switch (codeUpper) {

            // primaires
            case 'R' -> 0xFF0000; // Rouge
            case 'Y' -> 0xFFFF00; // Jaune
            case 'B' -> 0x0000FF; // Bleu
            case 'G' -> 0x00FF00; // Vert
            case 'C' -> 0x00FFFF; // Cyan
            case 'W' -> 0xFFFFFF; // Blanc
            case 'N' -> 0x000000; // Noir

            // secondaires / spé
            case 'P' -> 0x8000FF; // Violet
            case 'O' -> 0xFF8000; // Orange
            case 'M' -> 0x8B4513; // Marron
            case 'U' -> 0xFF66CC; // Rose
            case 'I' -> 0x800020; // Bordeaux
            case 'A' -> 0x808080; // Gris
            case 'D' -> 0xFFD700; // Doré
            case 'T' -> 0xFF00FF; // Magenta

            // couleurs définies par toi
            case 'S' -> 0xFFFF99; // Jaune désert
            case 'K' -> 0x808000; // Kaki
            case 'H' -> 0xCC99FF; // Purpur (majuscule)
            case 'E' -> 0xFFCC99; // Beige
            case 'Q' -> 0x99CC00; // Vert plaine

            default -> null;
        };
    }

    private static int darken(int rgb, float factor) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;

        r = clamp(Math.round(r * factor));
        g = clamp(Math.round(g * factor));
        b = clamp(Math.round(b * factor));

        return (r << 16) | (g << 8) | b;
    }

    private static int lighten(int rgb, float mixWhite) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;

        r = clamp(Math.round(r * (1f - mixWhite) + 255f * mixWhite));
        g = clamp(Math.round(g * (1f - mixWhite) + 255f * mixWhite));
        b = clamp(Math.round(b * (1f - mixWhite) + 255f * mixWhite));

        return (r << 16) | (g << 8) | b;
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }
}
