// file: src/main/java/fr/example/gui/economy/EconomyGuiController.java
package fr.example.gui.economy;

import fr.example.GameContext;
import fr.example.economy.ResourceType;
import fr.example.economy.TaxClass;
import fr.example.economy.TaxationService;
import fr.example.game.country.CountryRuntime;
import fr.example.gui.GuiContext;

public final class EconomyGuiController {

    private EconomyGuiController() {}

    public static void onOpen() {
        update();
    }

    public static void update() {

        CountryRuntime player = GameContext.getPlayerCountryOrNull();
        if (player == null) return;

        var eco = player.getEconomy();

        // argent
        GuiContext.set("money", String.valueOf(eco.get(ResourceType.MONEY)));

        // bornes issues des lois (country modifiers)
        int minL = TaxationService.getMin(TaxClass.LOWER, player.getModifiers());
        int maxL = TaxationService.getMax(TaxClass.LOWER, player.getModifiers());

        int minM = TaxationService.getMin(TaxClass.MIDDLE, player.getModifiers());
        int maxM = TaxationService.getMax(TaxClass.MIDDLE, player.getModifiers());

        int minU = TaxationService.getMin(TaxClass.UPPER, player.getModifiers());
        int maxU = TaxationService.getMax(TaxClass.UPPER, player.getModifiers());

        // valeurs actuelles (source économie)
        int lowerEco  = eco.getTaxRate(TaxClass.LOWER);
        int middleEco = eco.getTaxRate(TaxClass.MIDDLE);
        int upperEco  = eco.getTaxRate(TaxClass.UPPER);

        // ✅ IMPORTANT : si l'UI a déjà une valeur (drag slider), on la lit
        int lowerUi  = (int) GuiContext.getFloat("economy.tax.lower",  lowerEco);
        int middleUi = (int) GuiContext.getFloat("economy.tax.middle", middleEco);
        int upperUi  = (int) GuiContext.getFloat("economy.tax.upper",  upperEco);

        // clamp via lois
        int lower  = TaxationService.clampRate(TaxClass.LOWER,  lowerUi,  player.getModifiers());
        int middle = TaxationService.clampRate(TaxClass.MIDDLE, middleUi, player.getModifiers());
        int upper  = TaxationService.clampRate(TaxClass.UPPER,  upperUi,  player.getModifiers());

        // push dans l'économie si ça change
        if (lower != lowerEco)   eco.setTaxRate(TaxClass.LOWER, lower);
        if (middle != middleEco) eco.setTaxRate(TaxClass.MIDDLE, middle);
        if (upper != upperEco)   eco.setTaxRate(TaxClass.UPPER, upper);

        // bindings sliders + labels
        GuiContext.set("economy.tax.lower",  String.valueOf(lower));
        GuiContext.set("economy.tax.middle", String.valueOf(middle));
        GuiContext.set("economy.tax.upper",  String.valueOf(upper));

        // ✅ compat GUI si tu as "@economy.tax.lower%" collé (sinon tu peux supprimer ça)
        GuiContext.set("economy.tax.lower%",  String.valueOf(lower));
        GuiContext.set("economy.tax.middle%", String.valueOf(middle));
        GuiContext.set("economy.tax.upper%",  String.valueOf(upper));

        GuiContext.set("economy.tax.lower.min",  String.valueOf(minL));
        GuiContext.set("economy.tax.lower.max",  String.valueOf(maxL));

        GuiContext.set("economy.tax.middle.min", String.valueOf(minM));
        GuiContext.set("economy.tax.middle.max", String.valueOf(maxM));

        GuiContext.set("economy.tax.upper.min",  String.valueOf(minU));
        GuiContext.set("economy.tax.upper.max",  String.valueOf(maxU));

        // ✅ recettes totales (placeholder logique tant que jobs/revenus pas branchés)
        long industry = eco.get(ResourceType.INDUSTRY);
        double baseIncome = industry * 10.0;

        double avgRate = (lower + middle + upper) / 300.0; // 0..1
        long revenue = Math.round(baseIncome * avgRate);

        GuiContext.set("tax_revenue_total", String.valueOf(revenue));
    }
}