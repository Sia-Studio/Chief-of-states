// file: src/main/java/fr/example/ui/NanoVGRenderer.java
package fr.example.ui;

import fr.example.render.ColorUtils;
import fr.example.translations.TranslationManager;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NVGPaint;

import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.lwjgl.nanovg.NanoVG.*;
import static org.lwjgl.nanovg.NanoVGGL3.*;

/**
 * Renderer NanoVG (UI 2D).
 * 🔒 VERSION STABLE COS-WM
 *
 * ✅ Support couleurs §X...§! via ColoredText
 * ✅ drawImage(...) + cache images NanoVG (icônes projets nationaux, etc.)
 *
 * Fixes:
 * - normalisation path (Windows \ -> /)
 * - évite double "resources_ldn/"
 * - cache -1 non "poison" (retry possible)
 * - libération mémoire police (freeData=true)
 * - cache thread-safe (ConcurrentHashMap)
 *
 * ✅ PATCH 2026-03-05 :
 * - Traduction auto appliquée AU MOMENT DU DRAW texte :
 *   TranslationManager.trAuto(text)
 */
public final class NanoVGRenderer {

    private static volatile long vg = 0;
    private static volatile boolean initialized = false;

    private static final NVGColor COLOR = NVGColor.calloc();

    // =================================================
    // ALIGN CONSTANTS (STABLE)
    // =================================================
    public static final int ALIGN_LEFT_MIDDLE   = NVG_ALIGN_LEFT   | NVG_ALIGN_MIDDLE;
    public static final int ALIGN_RIGHT_MIDDLE  = NVG_ALIGN_RIGHT  | NVG_ALIGN_MIDDLE;
    public static final int ALIGN_CENTER_MIDDLE = NVG_ALIGN_CENTER | NVG_ALIGN_MIDDLE;

    public static final int ALIGN_CENTER_TOP    = NVG_ALIGN_CENTER | NVG_ALIGN_TOP;
    public static final int ALIGN_CENTER_BOTTOM = NVG_ALIGN_CENTER | NVG_ALIGN_BOTTOM;

    public static final int ALIGN_LEFT_TOP      = NVG_ALIGN_LEFT   | NVG_ALIGN_TOP;
    public static final int ALIGN_RIGHT_TOP     = NVG_ALIGN_RIGHT  | NVG_ALIGN_TOP;
    public static final int ALIGN_LEFT_BOTTOM   = NVG_ALIGN_LEFT   | NVG_ALIGN_BOTTOM;
    public static final int ALIGN_RIGHT_BOTTOM  = NVG_ALIGN_RIGHT  | NVG_ALIGN_BOTTOM;

    // =================================================
    // IMAGE CACHE (NanoVG)
    // =================================================
    // value: imageId (>0) or -1 (not found)
    private static final Map<String, Integer> IMAGE_CACHE = new ConcurrentHashMap<>();
    private static final NVGPaint PAINT = NVGPaint.calloc();

    private NanoVGRenderer() {}

    // getter stable
    public static long getVg() { return vg; }
    public static long getContext() { return vg; }

    // =================================================
    // INIT
    // =================================================
    public static void init() {
        if (initialized) return;

        vg = nvgCreate(NVG_ANTIALIAS | NVG_STENCIL_STROKES);
        if (vg == 0) {
            throw new IllegalStateException("❌ Impossible d'initialiser NanoVG");
        }

        ByteBuffer fontBuffer = loadFileToDirectBuffer("fonts/Verdana.ttf");

        // ✅ freeData = true -> NanoVG libère le buffer (évite fuite mémoire)
        int font = nvgCreateFontMem(vg, "default", fontBuffer, true);
        if (font == -1) {
            throw new IllegalStateException("❌ Échec de chargement de la police");
        }

        initialized = true;
        System.out.println("✅ NanoVG initialisé (police chargée)");
    }

    // =================================================
    // FRAME
    // =================================================
    public static void beginFrame(int w, int h) {
        if (!initialized || vg == 0) return;
        nvgBeginFrame(vg, w, h, 1.0f);
    }

    public static void endFrame() {
        if (!initialized || vg == 0) return;
        nvgEndFrame(vg);
    }

    // =================================================
    // TEXTE
    // =================================================
    public static void drawText(float x, float y, String text, float size) {
        if (!initialized || vg == 0) return;
        if (text == null || text.isBlank()) return;

        // ✅ PATCH : traduction auto globale au moment du draw
        text = TranslationManager.trAuto(text);
        if (text == null || text.isBlank()) return;

        nvgFontSize(vg, size);
        nvgFontFace(vg, "default");
        nvgTextAlign(vg, NVG_ALIGN_LEFT | NVG_ALIGN_TOP);

        if (containsColorCodes(text)) {
            drawColoredSegments(x, y, text, NVG_ALIGN_LEFT | NVG_ALIGN_TOP);
            return;
        }

        nvgRGBAf(1f, 1f, 1f, 1f, COLOR);
        nvgFillColor(vg, COLOR);
        nvgText(vg, x, y, text);
    }

    public static void drawTextAligned(float x, float y, String text, float size, int align) {
        if (!initialized || vg == 0) return;
        if (text == null || text.isBlank()) return;

        // ✅ PATCH : traduction auto globale au moment du draw
        text = TranslationManager.trAuto(text);
        if (text == null || text.isBlank()) return;

        nvgSave(vg);

        nvgFontSize(vg, size);
        nvgFontFace(vg, "default");
        nvgTextAlign(vg, align);

        if (containsColorCodes(text)) {
            drawColoredSegmentsAligned(x, y, text, align);
            nvgRestore(vg);
            return;
        }

        nvgRGBAf(1f, 1f, 1f, 1f, COLOR);
        nvgFillColor(vg, COLOR);
        nvgText(vg, x, y, text);

        nvgRestore(vg);
    }

    // =================================================
    // PANNEAU
    // =================================================
    public static void drawPanel(float x, float y, float w, float h, float alpha) {
        if (!initialized || vg == 0) return;

        nvgBeginPath(vg);
        nvgRect(vg, x, y, w, h);

        nvgRGBAf(0f, 0f, 0f, alpha, COLOR);
        nvgFillColor(vg, COLOR);
        nvgFill(vg);
    }

    // =================================================
    // ✅ IMAGE (pour icônes)
    // =================================================
    public static void drawImage(float x, float y, float w, float h, String path, float alpha) {
        if (!initialized || vg == 0) return;
        if (path == null || path.isBlank()) return;
        if (w <= 0 || h <= 0) return;

        String key = normalizeGuiPath(path);
        if (key.isEmpty()) return;

        int img = getOrLoadImage(key, false);
        if (img <= 0) return;

        float a = clamp01(alpha);

        nvgSave(vg);

        nvgImagePattern(vg, x, y, w, h, 0f, img, a, PAINT);

        nvgBeginPath(vg);
        nvgRect(vg, x, y, w, h);
        nvgFillPaint(vg, PAINT);
        nvgFill(vg);

        nvgRestore(vg);
    }

    /**
     * Permet de retenter le chargement d'une image auparavant "not found"
     * (utile quand tu ajoutes un fichier texture en cours de dev).
     */
    public static void reloadImage(String path) {
        if (!initialized || vg == 0) return;
        if (path == null || path.isBlank()) return;

        String key = normalizeGuiPath(path);
        if (key.isEmpty()) return;

        // supprime l'entrée et recharge
        Integer old = IMAGE_CACHE.remove(key);
        if (old != null && old > 0) {
            try { nvgDeleteImage(vg, old); } catch (Throwable ignored) {}
        }
        getOrLoadImage(key, true);
    }

    /** Clear complet du cache (debug/dev). */
    public static void clearImageCache() {
        if (vg != 0) {
            for (int img : IMAGE_CACHE.values()) {
                if (img > 0) {
                    try { nvgDeleteImage(vg, img); } catch (Throwable ignored) {}
                }
            }
        }
        IMAGE_CACHE.clear();
    }

    /** Retourne l'id image NanoVG (cache). -1 si introuvable. */
    private static int getOrLoadImage(String normalizedPath, boolean forceReload) {
        if (!forceReload) {
            Integer cached = IMAGE_CACHE.get(normalizedPath);
            if (cached != null) {
                // ✅ si -1 : on laisse l'appelant décider de forceReload via reloadImage()
                return cached;
            }
        } else {
            Integer old = IMAGE_CACHE.remove(normalizedPath);
            if (old != null && old > 0) {
                try { nvgDeleteImage(vg, old); } catch (Throwable ignored) {}
            }
        }

        String full = resolveResourcesLdnAbsolute(normalizedPath);
        int img = nvgCreateImage(vg, full, 0);
        if (img == 0) {
            IMAGE_CACHE.put(normalizedPath, -1);
            return -1;
        }

        IMAGE_CACHE.put(normalizedPath, img);
        return img;
    }

    // =================================================
    // ARC / DONUT (API UNIQUE)
    // =================================================
    public static void drawArc(
            float cx,
            float cy,
            float radius,
            float startAngle,
            float endAngle,
            String hexColor,
            float alpha
    ) {
        if (!initialized || vg == 0) return;

        float[] rgb;
        try {
            rgb = ColorUtils.hexToRGB(hexColor);
        } catch (Exception e) {
            rgb = new float[]{1f, 1f, 1f};
        }

        float thickness = radius * 0.28f;

        nvgSave(vg);

        nvgBeginPath(vg);
        nvgArc(vg, cx, cy, radius, startAngle, endAngle, NVG_CW);

        nvgRGBAf(rgb[0], rgb[1], rgb[2], clamp01(alpha), COLOR);

        nvgStrokeColor(vg, COLOR);
        nvgStrokeWidth(vg, thickness);
        nvgStroke(vg);

        nvgRestore(vg);
    }

    // =================================================
    // DEBUG
    // =================================================
    public static void drawDebugRect(float x, float y, float w, float h) {
        if (!initialized || vg == 0) return;

        nvgBeginPath(vg);
        nvgRect(vg, x, y, w, h);

        nvgRGBAf(1f, 0f, 1f, 0.35f, COLOR);
        nvgFillColor(vg, COLOR);
        nvgFill(vg);
    }

    // =================================================
    // CLEANUP
    // =================================================
    public static void cleanup() {
        if (vg != 0) {
            clearImageCache();
            nvgDelete(vg);
            vg = 0;
        }

        try { PAINT.free(); } catch (Throwable ignored) {}
        try { COLOR.free(); } catch (Throwable ignored) {}

        initialized = false;
    }

    // =================================================
    // INTERNAL HELPERS
    // =================================================
    private static float clamp01(float v) {
        if (Float.isNaN(v) || Float.isInfinite(v)) return 0f;
        if (v < 0f) return 0f;
        if (v > 1f) return 1f;
        return v;
    }

    private static String normalizeGuiPath(String path) {
        String p = path.trim().replace('\\', '/');

        while (p.contains("//")) p = p.replace("//", "/");

        if (p.startsWith("resources_ldn/")) {
            p = p.substring("resources_ldn/".length());
        }

        if (p.startsWith("./")) p = p.substring(2);

        return p.trim();
    }

    private static String resolveResourcesLdnAbsolute(String normalizedPath) {
        Path p = Paths.get("resources_ldn", normalizedPath)
                .toAbsolutePath()
                .normalize();
        return p.toString();
    }

    private static ByteBuffer loadFileToDirectBuffer(String relativePath) {
        try {
            Path path = Paths.get("resources_ldn", relativePath)
                    .toAbsolutePath()
                    .normalize();
            byte[] data = Files.readAllBytes(path);

            ByteBuffer buffer = org.lwjgl.system.MemoryUtil.memAlloc(data.length);
            buffer.put(data).flip();
            return buffer;
        } catch (Exception e) {
            throw new RuntimeException("❌ Erreur chargement fichier : " + relativePath, e);
        }
    }

    // =================================================
    // INTERNAL — COLORED TEXT
    // =================================================
    private static boolean containsColorCodes(String s) {
        return s.indexOf(ColoredText.MARK) >= 0 || s.indexOf('§') >= 0;
    }

    private static void setNVGColorARGB(int argb) {
        float a = ((argb >> 24) & 0xFF) / 255f;
        float r = ((argb >> 16) & 0xFF) / 255f;
        float g = ((argb >> 8) & 0xFF) / 255f;
        float b = (argb & 0xFF) / 255f;

        COLOR.r(r);
        COLOR.g(g);
        COLOR.b(b);
        COLOR.a(a);
    }

    private static float measureWidth(String s) {
        if (s == null || s.isEmpty()) return 0f;
        float[] bounds = new float[4];
        nvgTextBounds(vg, 0, 0, s, bounds);
        return Math.max(0f, bounds[2] - bounds[0]);
    }

    private static float measureTotalWidth(List<ColoredText.Segment> segs) {
        float sum = 0f;
        for (ColoredText.Segment seg : segs) {
            if (seg == null || seg.text == null || seg.text.isEmpty()) continue;
            sum += measureWidth(seg.text);
        }
        return sum;
    }

    /**
     * ✅ Remis : version LEFT/TOP (non aligned)
     */
    private static void drawColoredSegments(float x, float y, String text, int align) {

        List<ColoredText.Segment> segs = ColoredText.parse(text);

        nvgTextAlign(vg, align);

        float cx = x;

        for (ColoredText.Segment seg : segs) {
            if (seg == null || seg.text == null || seg.text.isEmpty()) continue;

            setNVGColorARGB(seg.argb);
            nvgFillColor(vg, COLOR);

            nvgText(vg, cx, y, seg.text);
            cx += measureWidth(seg.text);
        }

        // reset blanc
        setNVGColorARGB(0xFFFFFFFF);
        nvgFillColor(vg, COLOR);
    }

    /**
     * ✅ Remis : version aligned (center/right) avec calcul largeur totale
     */
    private static void drawColoredSegmentsAligned(float x, float y, String text, int align) {

        List<ColoredText.Segment> segs = ColoredText.parse(text);
        float totalW = measureTotalWidth(segs);

        int vAlign = NVG_ALIGN_MIDDLE;
        if ((align & NVG_ALIGN_TOP) != 0) vAlign = NVG_ALIGN_TOP;
        if ((align & NVG_ALIGN_BOTTOM) != 0) vAlign = NVG_ALIGN_BOTTOM;

        float startX = x;
        if ((align & NVG_ALIGN_CENTER) != 0) {
            startX = x - totalW / 2f;
        } else if ((align & NVG_ALIGN_RIGHT) != 0) {
            startX = x - totalW;
        }

        // on force LEFT pour dessiner les segments à la suite
        nvgTextAlign(vg, NVG_ALIGN_LEFT | vAlign);

        float cx = startX;

        for (ColoredText.Segment seg : segs) {
            if (seg == null || seg.text == null || seg.text.isEmpty()) continue;

            setNVGColorARGB(seg.argb);
            nvgFillColor(vg, COLOR);

            nvgText(vg, cx, y, seg.text);
            cx += measureWidth(seg.text);
        }

        // reset blanc
        setNVGColorARGB(0xFFFFFFFF);
        nvgFillColor(vg, COLOR);
    }
}