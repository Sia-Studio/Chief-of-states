// file: src/main/java/fr/example/gui/market/MarketGuiActionDispatcher.java
package fr.example.gui.market;

import fr.example.GameContext;
import fr.example.economy.market.MarketRuntime;
import fr.example.economy.market.MarketService;
import fr.example.game.country.CountryRuntime;
import fr.example.gui.GuiContext;
import fr.example.gui.GuiManager;

public final class MarketGuiActionDispatcher {

    private MarketGuiActionDispatcher() {}

    public static void handle(String action, String arg) {
        if (action == null || action.isBlank()) return;

        String a = action.trim();

        System.out.println("[MARKET][GUI][ACTION] action=" + a
                + (arg != null ? " arg=" + arg : ""));

        if ("market.open".equals(a)) {
            GuiManager.open("market");
            MarketGuiController.onOpen();
            return;
        }

        if ("market.open_trade".equals(a)) {
            GuiManager.open("market_trade");
            MarketTradeGuiController.onOpen();
            return;
        }

        // ✅ slider export (%): action="market.export.<i>" arg="<value>"
        if (a.startsWith("market.export.")) {
            String idxStr = a.substring("market.export.".length()).trim();
            if (idxStr.isEmpty()) return;

            int idx;
            try { idx = Integer.parseInt(idxStr); }
            catch (Exception e) { return; }

            long v;
            try { v = Long.parseLong(arg == null ? "0" : arg.trim()); }
            catch (Exception e) { v = 0L; }

            // ✅ bornes = modifiers min_export/max_export (injectées par MarketGuiController.update)
            long min = GuiContext.getLong("market.resources." + idx + ".export_min", 0L);
            long max = GuiContext.getLong("market.resources." + idx + ".export_max", 100L);

            // clamp hard % (sécurité)
            if (min < 0) min = 0;
            if (max > 100) max = 100;
            if (max < min) { long t = min; min = max; max = t; }

            if (v < min) v = min;
            if (v > max) v = max;

            // ✅ bind value (UI)
            GuiContext.set("market.resources." + idx + ".export_value", String.valueOf(v));

            // ✅ compute export amount = stock * % / 100
            long stock = GuiContext.getLong("market.resources." + idx + ".stock", 0L);
            long amount = 0L;
            if (stock > 0L && v > 0L) {
                amount = (stock * v) / 100L;
                if (amount < 0L) amount = 0L;
                if (amount > stock) amount = stock;
            }
            GuiContext.set("market.resources." + idx + ".export_amount", String.valueOf(amount));

            // ✅ persist to MarketRuntime (%)
            CountryRuntime player = GameContext.getPlayerCountryOrNull();
            if (player != null) {
                String resId = GuiContext.get("market.resources." + idx + ".id");
                if (resId != null && !resId.isBlank()) {
                    MarketRuntime mr = MarketService.getOrCreate(player);
                    mr.setExport(resId.trim(), v);
                }
            }
            return;
        }

        // ✅ slider custom duty (%): action="market.custom_duty.<i>" arg="<value>"
        if (a.startsWith("market.custom_duty.")) {
            String idxStr = a.substring("market.custom_duty.".length()).trim();
            if (idxStr.isEmpty()) return;

            int idx;
            try { idx = Integer.parseInt(idxStr); }
            catch (Exception e) { return; }

            long v;
            try { v = Long.parseLong(arg == null ? "0" : arg.trim()); }
            catch (Exception e) { v = 0L; }

            // ✅ bornes = modifiers min_custom_duty/max_custom_duty (injectées par MarketGuiController.update)
            long min = GuiContext.getLong("market.resources." + idx + ".custom_duty_min", 0L);
            long max = GuiContext.getLong("market.resources." + idx + ".custom_duty_max", 100L);

            // clamp hard % (sécurité)
            if (min < 0) min = 0;
            if (max > 100) max = 100;
            if (max < min) { long t = min; min = max; max = t; }

            if (v < min) v = min;
            if (v > max) v = max;

            // ✅ bind value (UI)
            GuiContext.set("market.resources." + idx + ".custom_duty_value", String.valueOf(v));

            // ✅ persist to MarketRuntime (%)
            CountryRuntime player = GameContext.getPlayerCountryOrNull();
            if (player != null) {
                String resId = GuiContext.get("market.resources." + idx + ".id");
                if (resId != null && !resId.isBlank()) {
                    MarketRuntime mr = MarketService.getOrCreate(player);
                    mr.setCustomDuty(resId.trim(), v);
                }
            }
            return;
        }
    }
}