package fr.example.gui.elements;

import fr.example.conditions.context.PartyContext;
import fr.example.gui.GuiContext;
import fr.example.gui.elements.data.GuiDonutDataset;
import fr.example.parties.Party;
import fr.example.parties.PartyRegistry;
import fr.example.ui.NanoVGRenderer;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.system.MemoryStack;

import java.lang.reflect.Method;
import java.util.*;

import static org.lwjgl.nanovg.NanoVG.*;

public final class GuiHalfDonut extends GuiElement {

    private PartyContext partyContext;
    private boolean leftSide = true;

    // ex:
    // policy.party_ctx
    // diplo.party_ctx
    // donut.public_support
    // donut.political_force
    private String dataKeyOverride = null;

    private static final boolean DEBUG_CTX  = true;
    private static final boolean DEBUG_VG   = true;
    private static final boolean DEBUG_DRAW = false;

    private boolean vgWarned = false;

    public GuiHalfDonut(String id) {
        super(id);
        setWidth(220);
        setHeight(110);
    }

    public void setPartyContext(PartyContext ctx) {
        this.partyContext = ctx;
    }

    public void setSide(String side) {
        this.leftSide = !"right".equalsIgnoreCase(side);
    }

    public void setData(String key) {
        if (key == null) {
            this.dataKeyOverride = null;
            return;
        }
        String k = key.trim();
        if (k.startsWith("@")) k = k.substring(1).trim();
        this.dataKeyOverride = k.isEmpty() ? null : k;
    }

    // =================================================
    // SOURCE
    // =================================================
    private SourceData resolveSourceData() {

        if (dataKeyOverride != null && !dataKeyOverride.isBlank()) {

            Object dsObj = GuiContext.getDataset(dataKeyOverride);
            if (dsObj instanceof GuiDonutDataset ds) {
                SourceData data = fromDataset(ds);
                if (data != null && !data.values.isEmpty()) {
                    return data;
                }
            }

            Object o = GuiContext.getObject(dataKeyOverride);
            if (o instanceof PartyContext pc) {
                SourceData data = fromPartyContext(pc);
                if (data != null && !data.values.isEmpty()) {
                    return data;
                }
            }

            if (DEBUG_CTX) {
                System.out.println("[DONUT][CTX] " + getId()
                        + " data=" + dataKeyOverride
                        + " missing/wrong type -> SKIP");
            }
            return null;
        }

        if (partyContext != null) {
            return fromPartyContext(partyContext);
        }

        String id = getId();
        boolean isDiplo = id != null && id.startsWith("diplo_");

        if (isDiplo) {
            PartyContext diplo = GuiContext.getObject("diplo.party_ctx");
            if (diplo != null) {
                return fromPartyContext(diplo);
            }

            String target = GuiContext.get("diplo_target_country");
            if (target != null && !target.isBlank()) {
                return null;
            }
        }

        PartyContext policy = GuiContext.getObject("policy.party_ctx");
        if (policy != null) {
            return fromPartyContext(policy);
        }

        return null;
    }

    private SourceData fromPartyContext(PartyContext ctx) {
        if (ctx == null) return null;

        Map<String, Integer> source =
                leftSide ? readPopularityMap(ctx) : readForceMap(ctx);

        if (source == null || source.isEmpty()) return null;

        SourceData out = new SourceData();

        for (var e : source.entrySet()) {
            String partyId = e.getKey();
            int value = e.getValue() == null ? 0 : e.getValue();

            if (partyId == null || partyId.isBlank() || value <= 0) continue;

            out.values.put(partyId, (float) value);
            out.colors.put(partyId, resolvePartyColorHexFallback(partyId));
        }

        return out.values.isEmpty() ? null : out;
    }

    private SourceData fromDataset(GuiDonutDataset ds) {
        if (ds == null) return null;

        List<?> slices = readSlices(ds);
        if (slices == null || slices.isEmpty()) return null;

        SourceData out = new SourceData();
        int idx = 0;

        for (Object slice : slices) {
            if (slice == null) continue;

            String id = readSliceId(slice);
            if (id == null || id.isBlank()) {
                id = "slice_" + idx;
            }

            float value = readSliceValue(slice);
            if (value <= 0f) {
                idx++;
                continue;
            }

            String colorHex = readSliceColorHex(slice);
            if (colorHex == null || colorHex.isBlank()) {
                colorHex = resolvePartyColorHexFallback(id);
            }

            out.values.put(id, value);
            out.colors.put(id, colorHex);
            idx++;
        }

        return out.values.isEmpty() ? null : out;
    }

    @SuppressWarnings("unchecked")
    private List<?> readSlices(GuiDonutDataset ds) {
        try {
            Method m = ds.getClass().getMethod("getSlices");
            Object out = m.invoke(ds);
            if (out instanceof List<?> list) return list;
        } catch (Throwable ignored) {}

        try {
            var f = ds.getClass().getDeclaredField("slices");
            f.setAccessible(true);
            Object out = f.get(ds);
            if (out instanceof List<?> list) return list;
        } catch (Throwable ignored) {}

        return Collections.emptyList();
    }

    private String readSliceId(Object slice) {
        Object v = tryCallNoArg(slice, "getId");
        if (v != null) return String.valueOf(v);

        v = tryCallNoArg(slice, "getLabel");
        if (v != null) return String.valueOf(v);

        try {
            var f = slice.getClass().getDeclaredField("id");
            f.setAccessible(true);
            Object out = f.get(slice);
            if (out != null) return String.valueOf(out);
        } catch (Throwable ignored) {}

        try {
            var f = slice.getClass().getDeclaredField("label");
            f.setAccessible(true);
            Object out = f.get(slice);
            if (out != null) return String.valueOf(out);
        } catch (Throwable ignored) {}

        return null;
    }

    private float readSliceValue(Object slice) {
        Object v = tryCallNoArg(slice, "getValue");
        if (v instanceof Number n) return n.floatValue();

        try {
            var f = slice.getClass().getDeclaredField("value");
            f.setAccessible(true);
            Object out = f.get(slice);
            if (out instanceof Number n) return n.floatValue();
        } catch (Throwable ignored) {}

        return 0f;
    }

    private String readSliceColorHex(Object slice) {
        Object v = tryCallNoArg(slice, "getColorHex");
        if (v != null) return normalizeHex(String.valueOf(v));

        v = tryCallNoArg(slice, "getColor");
        if (v instanceof String s) return normalizeHex(s);
        if (v instanceof Number n) return argbToHex(n.intValue());

        try {
            var f = slice.getClass().getDeclaredField("color");
            f.setAccessible(true);
            Object out = f.get(slice);
            if (out instanceof String s) return normalizeHex(s);
            if (out instanceof Number n) return argbToHex(n.intValue());
        } catch (Throwable ignored) {}

        return null;
    }

    private static String normalizeHex(String s) {
        if (s == null) return null;
        String out = s.trim();
        if (out.isEmpty()) return null;
        if (!out.startsWith("#")) out = "#" + out;
        return out;
    }

    private static String argbToHex(int argb) {
        int rgb = argb & 0x00FFFFFF;
        return String.format("#%06X", rgb);
    }

    // =================================================
    // VG
    // =================================================
    private long resolveVg() {
        try {
            long vg = NanoVGRenderer.getVg();
            if (vg != 0L) return vg;
        } catch (Throwable ignored) {}

        try {
            Class<?> c = Class.forName("fr.example.ui.NanoVGRenderer");
            for (String mname : List.of("getVg", "getVgHandle", "vg", "getContext")) {
                try {
                    Method m = c.getMethod(mname);
                    Object r = m.invoke(null);
                    if (r instanceof Number n) {
                        long vg = n.longValue();
                        if (vg != 0L) return vg;
                    }
                } catch (Throwable ignored) {}
            }

            try {
                var f = c.getDeclaredField("vg");
                f.setAccessible(true);
                Object r = f.get(null);
                if (r instanceof Number n) return n.longValue();
            } catch (Throwable ignored) {}
        } catch (Throwable ignored) {}

        return 0L;
    }

    // =================================================
    // RENDER
    // =================================================
    @Override
    public void renderNanoVG() {

        if (!visible || width <= 0 || height <= 0) return;

        long vg = resolveVg();
        if (vg == 0L) {
            if (DEBUG_VG && !vgWarned) {
                vgWarned = true;
                System.out.println("[DONUT][VG] " + getId()
                        + " vg=0 -> NanoVGRenderer handle not accessible");
            }
            return;
        }

        SourceData sourceData = resolveSourceData();
        if (sourceData == null || sourceData.values.isEmpty()) return;

        float sum = 0f;
        for (float v : sourceData.values.values()) {
            if (v > 0f) sum += v;
        }
        if (sum <= 0.0001f) return;

        float cx = finalX + width / 2f;
        float cy = finalY + height;
        float radius = Math.min(width, height * 2f) / 2f;

        List<String> ids = new ArrayList<>(sourceData.values.keySet());
        ids.sort((a, b) -> {
            int posa = safePartyPosition(a);
            int posb = safePartyPosition(b);
            if (posa != posb) return Integer.compare(posa, posb);
            return String.valueOf(a).compareToIgnoreCase(String.valueOf(b));
        });

        float startAngle = leftSide ? NVG_PI : -NVG_PI;
        float totalAngle = NVG_PI;

        int drawn = 0;

        for (String id : ids) {
            float v = sourceData.values.getOrDefault(id, 0f);
            if (v <= 0f) continue;

            float slice = totalAngle * (v / sum);
            float endAngle = startAngle + slice;

            String colorHex = sourceData.colors.getOrDefault(id, "#FFFFFF");
            drawArc(vg, cx, cy, radius, startAngle, endAngle, colorHex, 8f);

            startAngle = endAngle;
            drawn++;
        }

        if (DEBUG_DRAW) {
            System.out.println("[DONUT][DRAW] " + getId()
                    + " segments=" + drawn
                    + " sum=" + sum
                    + " ids=" + ids);
        }
    }

    // =================================================
    // PartyContext legacy
    // =================================================
    private static Map<String, Integer> readPopularityMap(PartyContext ctx) {
        Object v = tryCallNoArg(ctx, "getPopularities");
        if (v instanceof Map<?, ?> m) return normalizeMap(m);

        v = tryCallNoArg(ctx, "getPopularitiesRaw");
        if (v instanceof Map<?, ?> m2) return normalizeMap(m2);

        v = tryCallNoArg(ctx, "getPublicSupportRaw");
        if (v instanceof Map<?, ?> m3) return normalizeMap(m3);

        return Collections.emptyMap();
    }

    private static Map<String, Integer> readForceMap(PartyContext ctx) {
        Object v = tryCallNoArg(ctx, "getPoliticalForce");
        if (v instanceof Map<?, ?> m) return normalizeMap(m);

        v = tryCallNoArg(ctx, "getPoliticalForceRaw");
        if (v instanceof Map<?, ?> m2) return normalizeMap(m2);

        return readPopularityMap(ctx);
    }

    private static Map<String, Integer> normalizeMap(Map<?, ?> m) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (var e : m.entrySet()) {
            if (e.getKey() == null) continue;

            String k = String.valueOf(e.getKey());
            int val = 0;
            Object ev = e.getValue();

            if (ev instanceof Number num) {
                val = num.intValue();
            } else {
                try {
                    val = Integer.parseInt(String.valueOf(ev));
                } catch (Exception ignored) {}
            }

            out.put(k, val);
        }
        return out;
    }

    private static Object tryCallNoArg(Object obj, String name) {
        try {
            Method m = obj.getClass().getMethod(name);
            return m.invoke(obj);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static int safePartyPosition(String partyId) {
        try {
            Party p = PartyRegistry.get(partyId);
            if (p == null) return 0;
            try {
                Method m = p.getClass().getMethod("getPosition");
                Object v = m.invoke(p);
                if (v instanceof Number num) return num.intValue();
            } catch (Throwable ignored) {}
        } catch (Throwable ignored) {}
        return 0;
    }

    private static String resolvePartyColorHexFallback(String partyId) {
        try {
            Party p = PartyRegistry.get(partyId);
            if (p != null) {
                String c = tryGetString(p, "getColor");
                if (c == null) c = tryGetString(p, "getHexa");
                if (c != null && !c.isBlank()) {
                    c = c.trim();
                    if (!c.startsWith("#")) c = "#" + c;
                    return c;
                }
            }
        } catch (Throwable ignored) {}

        int h = (partyId == null ? 0 : partyId.hashCode());
        int r = 80 + (Math.abs(h) % 150);
        int g = 80 + (Math.abs(h / 7) % 150);
        int b = 80 + (Math.abs(h / 13) % 150);
        return String.format("#%02X%02X%02X", r, g, b);
    }

    private static String tryGetString(Object obj, String method) {
        try {
            Method m = obj.getClass().getMethod(method);
            Object v = m.invoke(obj);
            return (v != null) ? String.valueOf(v) : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    // =================================================
    // DRAW
    // =================================================
    private void drawArc(long vg, float cx, float cy, float r, float a0, float a1, String colorHex, float stroke) {
        int col = parseHexColor(colorHex, 0xFFFFFFFF);

        nvgBeginPath(vg);
        nvgArc(vg, cx, cy, r, a0, a1, NVG_CW);
        nvgStrokeWidth(vg, stroke);

        try (MemoryStack stack = MemoryStack.stackPush()) {
            NVGColor c = NVGColor.malloc(stack);
            byte rr = (byte) ((col >> 16) & 0xFF);
            byte gg = (byte) ((col >> 8) & 0xFF);
            byte bb = (byte) (col & 0xFF);
            byte aa = (byte) ((col >> 24) & 0xFF);
            nvgRGBA(rr, gg, bb, aa, c);
            nvgStrokeColor(vg, c);
        }

        nvgStroke(vg);
    }

    private static int parseHexColor(String hex, int fallback) {
        if (hex == null) return fallback;
        String h = hex.trim();
        if (h.startsWith("#")) h = h.substring(1);
        if (h.length() != 6) return fallback;
        try {
            int rgb = Integer.parseInt(h, 16);
            return 0xFF000000 | rgb;
        } catch (Exception e) {
            return fallback;
        }
    }

    @Override
    public void render() {}

    @Override
    public void update(long window) {}

    private static final class SourceData {
        final Map<String, Float> values = new LinkedHashMap<>();
        final Map<String, String> colors = new LinkedHashMap<>();
    }
}