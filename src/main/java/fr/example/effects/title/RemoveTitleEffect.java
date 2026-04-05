// file: src/main/java/fr/example/effects/title/RemoveTitleEffect.java
package fr.example.effects.title;

import fr.example.effects.Effect;
import fr.example.effects.EffectContext;
import fr.example.game.country.CountryRuntime;
import fr.example.title.TitleRuntimeService;

/**
 * Effet : retire un title runtime du pays courant.
 */
public final class RemoveTitleEffect implements Effect {

    private final String titleId;

    public RemoveTitleEffect(String titleId) {
        this.titleId = titleId;
    }

    @Override
    public void apply(EffectContext ctx) {
        if (ctx == null) return;

        CountryRuntime country = ctx.getCountry();
        if (country == null) return;

        TitleRuntimeService.removeTitle(country, titleId);

        System.out.println(
                "[EFFECT][TITLE] remove_title="
                        + titleId
                        + " country=" + country.getId()
                        + " activeTitles=" + country.getActiveTitleIdsInAddOrder()
        );
    }
}