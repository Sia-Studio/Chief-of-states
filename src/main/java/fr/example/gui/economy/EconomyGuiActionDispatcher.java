// file: src/main/java/fr/example/gui/economy/EconomyGuiActionDispatcher.java
package fr.example.gui.economy;

import fr.example.GameContext;
import fr.example.economy.TaxClass;
import fr.example.economy.TaxationService;
import fr.example.game.country.CountryRuntime;

public final class EconomyGuiActionDispatcher {

    private EconomyGuiActionDispatcher() {}

    public static void handle(String action, String arg) {

        if (action == null || action.isBlank()) return;

        // ✅ Support format slider: "economy.set_tax.lower.37"
        ParsedAction pa = splitNumericSuffix(action);
        if (pa != null) {
            action = pa.baseAction;
            arg = pa.suffixNumber;
        }

        CountryRuntime player = GameContext.getPlayerCountryOrNull();
        if (player == null) return;

        switch (action) {

            case "economy.open" -> {
                fr.example.gui.GuiManager.open("economy");
                EconomyGuiController.onOpen();
            }

            case "economy.set_tax.lower" -> setTax(player, TaxClass.LOWER, arg);
            case "economy.set_tax.middle" -> setTax(player, TaxClass.MIDDLE, arg);
            case "economy.set_tax.upper" -> setTax(player, TaxClass.UPPER, arg);

            default -> {
                // ignore
            }
        }
    }

    private static void setTax(CountryRuntime player, TaxClass cls, String arg) {

        int current = player.getEconomy().getTaxRate(cls);
        int wanted = parseIntSafe(arg, current);

        int clamped = TaxationService.clampRate(cls, wanted, player.getModifiers());
        player.getEconomy().setTaxRate(cls, clamped);

        // refresh UI
        EconomyGuiController.update();

        System.out.println("[ECONOMY][TAX] " + cls + " wanted=" + wanted + " clamped=" + clamped);
    }

    private static int parseIntSafe(String s, int def) {
        if (s == null) return def;
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return def;
        }
    }

    private static ParsedAction splitNumericSuffix(String raw) {
        int lastDot = raw.lastIndexOf('.');
        if (lastDot <= 0 || lastDot >= raw.length() - 1) return null;

        String suffix = raw.substring(lastDot + 1).trim();
        if (suffix.isEmpty()) return null;

        boolean isNumber = true;
        for (int i = 0; i < suffix.length(); i++) {
            if (!Character.isDigit(suffix.charAt(i))) { isNumber = false; break; }
        }
        if (!isNumber) return null;

        ParsedAction out = new ParsedAction();
        out.baseAction = raw.substring(0, lastDot);
        out.suffixNumber = suffix;
        return out;
    }

    private static final class ParsedAction {
        String baseAction;
        String suffixNumber;
    }
}
