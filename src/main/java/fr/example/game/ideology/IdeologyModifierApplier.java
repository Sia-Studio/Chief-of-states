package fr.example.game.ideology;

import fr.example.economy.modifier.ModifierKeys;
import fr.example.ideology.Ideology;
import fr.example.economy.modifier.ModifierContainer;
import fr.example.modifier.ModifierInstance;

public class IdeologyModifierApplier {

    private IdeologyModifierApplier() {}

    public static void apply(
            Ideology ideology,
            ModifierContainer modifiers
    ) {
        if (ideology == null || modifiers == null) return;

        switch (ideology.getId()) {

            case "communism" -> {
                modifiers.add(
                        ModifierInstance.permanent(
                                "ideology_communism_industry",
                                ModifierKeys.INDUSTRY_OUTPUT,
                                0.20
                        )
                );
            }

            case "liberalism" -> {
                modifiers.add(
                        ModifierInstance.permanent(
                                "ideology_liberal_money",
                                ModifierKeys.MONEY_INCOME,
                                0.15
                        )
                );
            }
        }
    }
}
