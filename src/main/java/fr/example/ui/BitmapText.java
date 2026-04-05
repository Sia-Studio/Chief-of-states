package fr.example.ui;

import fr.example.translations.TranslationManager;

/**
 * BitmapText — façade TEXTE COS-WM
 *
 * 🔒 RÈGLE :
 * - Tous les textes UI passent par NanoVG
 * - Support UTF-8 complet (é è à ù ç É & …)
 * - ✅ Support couleurs §X...§! (via ColoredNanoVGText)
 * - ✅ Traduction dynamique au moment du draw
 */
public final class BitmapText {

    private static boolean initialized = false;

    private BitmapText() {}

    public static void init() {
        if (initialized) return;

        NanoVGRenderer.init();

        initialized = true;
        System.out.println("[TEXT] BitmapText initialized (NanoVG UTF-8)");
    }

    public static void drawText(
            String text,
            float x,
            float y,
            int size
    ) {
        if (!initialized) {
            init();
        }

        if (text == null || text.isEmpty()) return;

        // ✅ IMPORTANT : traduction live au rendu
        text = TranslationManager.trAuto(text);
        if (text == null || text.isBlank()) return;

        // ✅ Support couleurs
        if (text.indexOf(ColoredText.MARK) >= 0) {
            long vg = NanoVGRenderer.getContext();

            ColoredNanoVGText.drawPositionButtonText(
                    vg,
                    text,
                    (int) x,
                    (int) y,
                    10_000,
                    10_000,
                    size,
                    null
            );
            return;
        }

        NanoVGRenderer.drawText(
                x,
                y,
                text,
                size
        );
    }
}