package fr.example.effects.politics;

import fr.example.effects.Effect;
import fr.example.effects.EffectContext;
import fr.example.game.country.CountryRuntime;
import fr.example.gui.GuiContext;
import fr.example.characters.CharacterData;
import fr.example.characters.CharacterService;

/**
 * Effet : définit le président du pays courant
 * et synchronise le GUI via le GuiContext (STRING ONLY).
 */
public final class SetPresidentEffect implements Effect {

    private final String characterId;

    public SetPresidentEffect(String characterId) {
        this.characterId = characterId;
    }

    @Override
    public void apply(EffectContext ctx) {

        if (ctx == null || ctx.getCountry() == null) return;

        CountryRuntime country = ctx.getCountry();

        CharacterData character =
                CharacterService.getById(characterId);

        if (character == null) {
            System.err.println(
                    "[SET_PRESIDENT] Unknown character id: "
                            + characterId
            );
            return;
        }

        // =========================
        // RUNTIME UPDATE
        // =========================
        country.setPresident(character);

        // =========================
        // GUI CONTEXT UPDATE
        // =========================
        GuiContext.set(
                "character_president_name",
                character.getName()
        );

        GuiContext.set(
                "character_president_portrait",
                character.getPortraitTexture()
        );

        System.out.println(
                "[SET_PRESIDENT] "
                        + character.getName()
                        + " is now president of "
                        + country.getName()
        );
    }
}
