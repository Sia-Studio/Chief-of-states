// file: src/main/java/fr/example/effects/title/SetTitleEffect.java
package fr.example.effects.title;

import fr.example.effects.Effect;
import fr.example.effects.EffectContext;
import fr.example.game.country.CountryRuntime;
import fr.example.title.TitleRuntimeService;

/**
 * Effet : remplace les titles runtime explicites du pays courant
 * par un seul title.
 */
public final class SetTitleEffect implements Effect {

    private final String titleId;

    public SetTitleEffect(String titleId) {
        this.titleId = titleId;
    }

    @Override
    public void apply(EffectContext ctx) {
        if (ctx == null) return;

        CountryRuntime country = ctx.getCountry();
        if (country == null) return;

        TitleRuntimeService.setTitle(country, titleId);

        System.out.println(
                "[EFFECT][TITLE] set_title="
                        + titleId
                        + " country=" + country.getId()
                        + " activeTitles=" + country.getActiveTitleIdsInAddOrder()
        );
    }
}