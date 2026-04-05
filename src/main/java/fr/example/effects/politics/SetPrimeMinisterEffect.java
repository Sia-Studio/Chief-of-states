package fr.example.effects.politics;

import fr.example.effects.Effect;
import fr.example.effects.EffectContext;
import fr.example.characters.CharacterData;
import fr.example.characters.CharacterService;

public final class SetPrimeMinisterEffect implements Effect {

    private final String characterId;

    public SetPrimeMinisterEffect(String characterId) {
        this.characterId = characterId;
    }

    @Override
    public void apply(EffectContext ctx) {

        CharacterData character =
                CharacterService.getById(characterId);

        if (character == null) {
            System.err.println(
                    "❌ Premier ministre introuvable : " + characterId
            );
            return;
        }

        ctx.getCountry().setPrimeMinister(character);

        System.out.println(
                "[POLITICS] New prime minister = "
                        + character.getName()
        );
    }
}
