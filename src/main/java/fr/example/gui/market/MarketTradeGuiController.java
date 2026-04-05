// file: src/main/java/fr/example/gui/market/MarketTradeGuiController.java
package fr.example.gui.market;

import fr.example.GameContext;
import fr.example.game.World;
import fr.example.gui.GuiContext;
import fr.example.map.State;
import fr.example.translations.TranslationManager;

import java.util.*;

/**
 * MarketTradeGuiController — COS WM
 *
 * Injecte:
 * - market.trade.countries.count
 * - market.trade.countries.i.id
 * - market.trade.countries.i.name
 * - market.trade.countries.i.flag
 * - market.trade.countries.i.state_count
 */
public final class MarketTradeGuiController {

    private static final String UNKNOWN_FLAG = "textures/flags/unknown.png";

    private MarketTradeGuiController() {}

    public static void onOpen() {
        update();
    }

    public static void update() {

        World w = GameContext.getWorld();
        if (w == null) {
            System.err.println("[MARKET][TRADE] world=null");
            GuiContext.set("market.trade.countries.count", "0");
            return;
        }

        // ownerId -> stateCount
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (State s : w.getStates()) {
            if (s == null) continue;
            String owner = s.getOwner();
            if (owner == null || owner.isBlank()) continue;
            counts.put(owner, counts.getOrDefault(owner, 0) + 1);
        }

        List<Row> rows = new ArrayList<>();
        for (var e : counts.entrySet()) {
            String id = e.getKey();
            int stateCount = e.getValue() == null ? 0 : e.getValue();
            if (stateCount <= 0) continue;

            String name = TranslationManager.trAuto(id); // ✅ bon nom de méthode
            String flag = guessFlagPath(id);

            rows.add(new Row(id, name, flag, stateCount));
        }

        rows.sort(Comparator.comparing(r -> r.name.toLowerCase(Locale.ROOT)));

        GuiContext.set("market.trade.countries.count", String.valueOf(rows.size()));
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            GuiContext.set("market.trade.countries." + i + ".id", r.id);
            GuiContext.set("market.trade.countries." + i + ".name", r.name);
            GuiContext.set("market.trade.countries." + i + ".flag", r.flag);
            GuiContext.set("market.trade.countries." + i + ".state_count", String.valueOf(r.stateCount));
        }

        System.out.println("[MARKET][TRADE] injected countries=" + rows.size());
    }

    private static String guessFlagPath(String countryId) {
        if (countryId == null || countryId.isBlank()) return UNKNOWN_FLAG;
        // adapte ici si ton dossier flags est différent
        return "textures/flags/" + countryId + ".png";
    }

    private record Row(String id, String name, String flag, int stateCount) {}
}