package fr.example.effects.state;

import fr.example.effects.Effect;
import fr.example.effects.EffectContext;
import fr.example.map.MapRenderInvalidation;
import fr.example.map.State;

public final class SetOwnerEffect implements Effect {

    private final String countryId;

    public SetOwnerEffect(String countryId) {
        this.countryId = countryId;
    }

    @Override
    public void apply(EffectContext ctx) {

        State state = ctx.getState();
        if (state == null) {
            System.err.println("[SET_OWNER] No state in context");
            return;
        }

        state.setOwner(countryId);

        // ✅ refresh map seulement sur ce state
        MapRenderInvalidation.invalidatePolitical(state.getId());

        System.out.println("[STATE] " + state.getId() + " owner set to " + countryId);
    }
}
