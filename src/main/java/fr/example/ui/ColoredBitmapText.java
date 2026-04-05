package fr.example.ui;

/**
 * ColoredBitmapText — compat §X ... §!
 *
 * ✅ Chez COS WM, BitmapText/NanoVG ne dépend PAS de glColor.
 * Donc on délègue simplement à BitmapText avec la chaîne complète :
 * NanoVGRenderer s'occupe de parser §.
 */
public final class ColoredBitmapText {

    private ColoredBitmapText() {}

    public static void draw(String text, int x, int y, int size) {
        if (text == null || text.isBlank()) return;

        // ✅ on ne split plus / on ne fait plus glColor
        BitmapText.drawText(text, x, y, size);
    }
}
