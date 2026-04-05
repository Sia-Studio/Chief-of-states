// file: src/main/java/fr/example/gui/market/MarketTradeGuiActionDispatcher.java
package fr.example.gui.market;

import fr.example.gui.GuiManager;

public final class MarketTradeGuiActionDispatcher {

    private MarketTradeGuiActionDispatcher() {}

    public static void handle(String action, String arg) {
        if (action == null || action.isBlank()) return;

        String a = action.trim();

        System.out.println("[MARKET_TRADE][GUI][ACTION] action=" + a
                + (arg != null ? " arg=" + arg : ""));

        if ("market_trade.open".equals(a)) {
            GuiManager.open("market_trade");
            MarketTradeGuiController.onOpen();
            return;
        }

        if ("market_trade.select_country".equals(a)) {
            // arg = index (car GAD découpe suffix numérique)
            if (arg == null || arg.isBlank()) return;

            // TODO: ici tu ouvriras market_negociation
            // Exemple:
            // String countryId = GuiContext.get("market.trade.countries." + arg + ".id");
            // GuiManager.open("market_negociation");
            // MarketNegociationGuiController.openForCountry(countryId);

            System.out.println("[MARKET_TRADE] select_country index=" + arg);
            return;
        }
    }
}