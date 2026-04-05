// file: src/main/java/fr/example/gui/market/MarketGuiController.java
package fr.example.gui.market;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.example.GameContext;
import fr.example.economy.market.MarketRuntime;
import fr.example.economy.market.MarketService;
import fr.example.game.country.CountryRuntime;
import fr.example.gui.GuiContext;

import java.io.File;
import java.util.*;

public final class MarketGuiController {

    private MarketGuiController() {}

    private static final String RES_FILE = "resources_ldn/resources/resources.json";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static volatile boolean loaded = false;

    private static final class ResourceRow {
        final String id;
        final String icon;
        final long defaultValue;
        final long cost;

        ResourceRow(String id, String icon, long defaultValue, long cost) {
            this.id = id;
            this.icon = icon;
            this.defaultValue = defaultValue;
            this.cost = cost;
        }
    }

    private static String viewId = "resources";

    public static void setView(String screenId) {
        viewId = (screenId == null ? "resources" : screenId.trim());
    }

    public static String getViewId() {
        return viewId;
    }

    private static final List<ResourceRow> resources = new ArrayList<>();

    private static void ensureLoaded() {
        if (loaded) return;
        loaded = true;

        resources.clear();

        try {
            File f = new File(RES_FILE);
            if (!f.exists()) {
                System.err.println("[MARKET] Missing " + RES_FILE);
                return;
            }

            JsonNode root = JSON.readTree(f);
            JsonNode arr = (root != null) ? root.get("resources") : null;

            if (arr == null || !arr.isArray()) {
                System.err.println("[MARKET] Invalid resources.json: missing 'resources' array");
                return;
            }

            for (JsonNode n : arr) {
                if (n == null || !n.isObject()) continue;

                String id = n.path("id").asText("").trim();
                if (id.isBlank()) continue;

                String icon = n.path("icon").asText("").trim();
                long defV = n.path("defaultValue").asLong(0);
                long cost = n.path("cost").asLong(1);

                resources.add(new ResourceRow(id, icon, defV, cost));
            }

            System.out.println("[MARKET] Loaded resources=" + resources.size());
        } catch (Exception e) {
            System.err.println("[MARKET] Failed to load " + RES_FILE + " : " + e);
        }
    }

    public static void onOpen() {
        update();
    }

    // =================================================
    // EXPORT BOUNDS (from modifiers) — returns % 0..100
    // =================================================

    private static boolean DUMPED_KEYS_ONCE = false;

    private static long getMinExportBoundPercent(CountryRuntime c) {
        return readBoundPercentFromModifiers(c, "min_export", 0L);
    }

    private static long getMaxExportBoundPercent(CountryRuntime c) {
        return readBoundPercentFromModifiers(c, "max_export", 100L);
    }

    // =================================================
    // ✅ CUSTOM DUTY BOUNDS (from modifiers) — returns % 0..100
    // =================================================

    private static long getMinCustomDutyBoundPercent(CountryRuntime c) {
        return readBoundPercentFromModifiers(c, "min_custom_duty", 0L);
    }

    private static long getMaxCustomDutyBoundPercent(CountryRuntime c) {
        return readBoundPercentFromModifiers(c, "max_custom_duty", 100L);
    }

    private static long readBoundPercentFromModifiers(CountryRuntime c, String wantKey, long defIfNotFound) {
        if (c == null) return defIfNotFound;

        String want = (wantKey == null ? "" : wantKey.trim().toLowerCase(Locale.ROOT));
        if (want.isEmpty()) return defIfNotFound;

        double sum = 0.0;
        boolean found = false;

        int modsCount = 0;
        Map<String, Double> keySums = new TreeMap<>();

        try {
            var container = c.getModifiers();
            if (container != null) {
                var all = container.getAll();
                modsCount = (all == null) ? 0 : all.size();

                if (all != null) {
                    for (var inst : all) {
                        if (inst == null) continue;

                        String k;
                        double v;
                        try {
                            k = inst.getKey();
                            v = inst.getValue();
                        } catch (Throwable t) {
                            continue;
                        }

                        if (k == null) continue;

                        String lk = k.trim().toLowerCase(Locale.ROOT);
                        if (lk.isEmpty()) continue;

                        keySums.put(lk, keySums.getOrDefault(lk, 0.0) + v);

                        boolean isWanted;
                        if (want.equals(lk)) {
                            isWanted = true;
                        } else {
                            String compact = lk.replace("_", "");
                            String wantCompact = want.replace("_", "");
                            isWanted = compact.equals(wantCompact)
                                    || compact.startsWith(wantCompact);
                        }

                        if (isWanted) {
                            sum += v;
                            found = true;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}

        if (!found && !DUMPED_KEYS_ONCE) {
            DUMPED_KEYS_ONCE = true;
            int shown = 0;
            for (var e : keySums.entrySet()) {
                shown++;
                if (shown >= 60) {
                    break;
                }
            }
        }

        if (!found) return defIfNotFound;

        // convert ratio vs percent
        double percent = (Math.abs(sum) <= 1.5) ? (sum * 100.0) : sum;

        long out = Math.round(percent);
        if (out < 0) out = 0;
        if (out > 100) out = 100;
        return out;
    }

    private static long clamp(long v, long min, long max) {
        if (v < min) return min;
        if (v > max) return max;
        return v;
    }

    public static void onSetExportForIndex(int index, long value) {
        ensureLoaded();
        if (index < 0 || index >= resources.size()) return;

        CountryRuntime player = GameContext.getPlayerCountryOrNull();
        if (player == null) return;

        long min = getMinExportBoundPercent(player);
        long max = getMaxExportBoundPercent(player);
        if (max < min) { long t = min; min = max; max = t; }

        if (min < 0) min = 0;
        if (max > 100) max = 100;
        if (min > 100) min = 100;
        if (max < 0) max = 0;
        if (max < min) max = min;

        long v = clamp(value, min, max);

        ResourceRow r = resources.get(index);
        MarketRuntime mr = MarketService.getOrCreate(player);
        mr.setExport(r.id, v);

        GuiContext.set("market.resources." + index + ".export_value", String.valueOf(v));
    }

    public static void onSetCustomDutyForIndex(int index, long value) {
        ensureLoaded();
        if (index < 0 || index >= resources.size()) return;

        CountryRuntime player = GameContext.getPlayerCountryOrNull();
        if (player == null) return;

        long min = getMinCustomDutyBoundPercent(player);
        long max = getMaxCustomDutyBoundPercent(player);
        if (max < min) { long t = min; min = max; max = t; }

        if (min < 0) min = 0;
        if (max > 100) max = 100;
        if (min > 100) min = 100;
        if (max < 0) max = 0;
        if (max < min) max = min;

        long v = clamp(value, min, max);

        ResourceRow r = resources.get(index);
        MarketRuntime mr = MarketService.getOrCreate(player);
        mr.setCustomDuty(r.id, v);

        GuiContext.set("market.resources." + index + ".custom_duty_value", String.valueOf(v));
    }

    // =================================================
    // UPDATE (inject export_* + custom_duty_* + ✅ cost_base/cost_current)
    // =================================================
    public static void update() {

        ensureLoaded();

        CountryRuntime player = GameContext.getPlayerCountryOrNull();
        if (player == null) return;

        var eco = player.getEconomy();
        MarketRuntime mr = MarketService.getOrCreate(player);

        GuiContext.set("market.resources.count", String.valueOf(resources.size()));

        long exportMin = getMinExportBoundPercent(player);
        long exportMax = getMaxExportBoundPercent(player);
        if (exportMax < exportMin) { long t = exportMin; exportMin = exportMax; exportMax = t; }
        if (exportMin < 0) exportMin = 0;
        if (exportMax > 100) exportMax = 100;
        if (exportMax < exportMin) exportMax = exportMin;

        long dutyMin = getMinCustomDutyBoundPercent(player);
        long dutyMax = getMaxCustomDutyBoundPercent(player);
        if (dutyMax < dutyMin) { long t = dutyMin; dutyMin = dutyMax; dutyMax = t; }
        if (dutyMin < 0) dutyMin = 0;
        if (dutyMax > 100) dutyMax = 100;
        if (dutyMax < dutyMin) dutyMax = dutyMin;

        for (int i = 0; i < resources.size(); i++) {
            ResourceRow r = resources.get(i);

            GuiContext.set("market.resources." + i + ".id", r.id);

            GuiContext.set("market.resources." + i + ".icon",
                    (r.icon == null || r.icon.isBlank())
                            ? "textures/resources/unknown.png"
                            : r.icon
            );

            long stock = 0L;
            try { stock = eco.getResource(r.id); } catch (Throwable ignored) {}

            GuiContext.set("market.resources." + i + ".stock", String.valueOf(stock));

            // export bounds + value
            GuiContext.set("market.resources." + i + ".export_min", String.valueOf(exportMin));
            GuiContext.set("market.resources." + i + ".export_max", String.valueOf(exportMax));

            long exportPercent = 0L;
            try { exportPercent = mr.getExport(r.id); } catch (Throwable ignored) {}
            if (exportPercent < exportMin) exportPercent = exportMin;
            if (exportPercent > exportMax) exportPercent = exportMax;

            GuiContext.set("market.resources." + i + ".export_value", String.valueOf(exportPercent));

            long exportAmount = 0L;
            if (stock > 0L && exportPercent > 0L) {
                exportAmount = (stock * exportPercent) / 100L;
                if (exportAmount < 0L) exportAmount = 0L;
                if (exportAmount > stock) exportAmount = stock;
            }
            GuiContext.set("market.resources." + i + ".export_amount", String.valueOf(exportAmount));

            // custom duty bounds + value
            GuiContext.set("market.resources." + i + ".custom_duty_min", String.valueOf(dutyMin));
            GuiContext.set("market.resources." + i + ".custom_duty_max", String.valueOf(dutyMax));

            long dutyPercent = 0L;
            try { dutyPercent = mr.getCustomDuty(r.id); } catch (Throwable ignored) {}
            if (dutyPercent < dutyMin) dutyPercent = dutyMin;
            if (dutyPercent > dutyMax) dutyPercent = dutyMax;

            GuiContext.set("market.resources." + i + ".custom_duty_value", String.valueOf(dutyPercent));

            // ✅ NEW: cost base + cost current (dynamic)
            GuiContext.set("market.resources." + i + ".cost_base", String.valueOf(r.cost));

            double cur = (double) r.cost;
            try { cur = mr.getCurrentCostOrDefault(r.id, (double) r.cost); } catch (Throwable ignored) {}
            GuiContext.set("market.resources." + i + ".cost_current", format2(cur));
        }
    }

    private static String format2(double v) {
        return String.format(Locale.US, "%.2f", v);
    }
}