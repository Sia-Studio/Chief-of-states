package fr.example.effects.state;

import fr.example.effects.Effect;
import fr.example.effects.EffectContext;
import fr.example.map.State;

import java.util.List;

public final class RetrocedeEffect implements Effect {

    // null => auto
    private final String targetCountryId;

    /** ✅ AUTO : donne au 1er claimant légitime (≠ owner) */
    public RetrocedeEffect() {
        this.targetCountryId = null;
    }

    /** ✅ EXPLICITE : donne au pays donné (si ≠ owner) */
    public RetrocedeEffect(String targetCountryId) {
        this.targetCountryId = sanitizeId(targetCountryId);
    }

    // =================================================
    // APPLY (decisions/events via EffectContext)
    // =================================================
    @Override
    public void apply(EffectContext ctx) {

        if (ctx == null) return;

        State state = ctx.getState();
        if (state == null || state.isOcean()) {
            System.out.println("[EFFECT][RETROCEDE] state=null/ocean -> skip");
            return;
        }

        String to = resolveTarget(state);
        if (to == null) {
            System.out.println("[EFFECT][RETROCEDE] no valid target -> skip state=" + state.getId());
            return;
        }

        applyToStateDirect(state, to);
    }

    // =================================================
    // APPLY (GUI direct)
    // =================================================
    public void applyToStateDirect(State state) {
        if (state == null || state.isOcean()) return;

        String to = resolveTarget(state);
        if (to == null) return;

        applyToStateDirect(state, to);
    }

    private void applyToStateDirect(State state, String toCountryId) {

        String owner = state.getOwner();
        if (owner == null) owner = "";

        if (toCountryId.equalsIgnoreCase(owner)) {
            System.out.println("[EFFECT][RETROCEDE] target is owner -> skip state=" + state.getId());
            return;
        }

        state.setOwner(toCountryId);

        // ✅ invalide la map politique (re-render au prochain frame)
        fr.example.map.MapRenderInvalidation.invalidatePolitical(state.getId());

        System.out.println("[EFFECT][RETROCEDE] state=" + state.getId()
                + " owner " + owner + " -> " + toCountryId);
    }

    // =================================================
    // Target resolution
    // =================================================
    private String resolveTarget(State state) {

        String owner = state.getOwner();
        if (owner == null) owner = "";

        // target explicite
        if (targetCountryId != null && !targetCountryId.isBlank()) {
            if (!targetCountryId.equalsIgnoreCase(owner)) return targetCountryId;
            return null;
        }

        // auto : 1er claimant légitime != owner
        List<String> claims = state.getLegitimateClaim();
        for (String c : claims) {
            if (c == null || c.isBlank()) continue;
            String id = c.trim();
            if (id.equalsIgnoreCase(owner)) continue;
            return id;
        }

        return null;
    }

    private static String sanitizeId(String raw) {
        if (raw == null) return null;
        String s = raw.trim();

        if (s.isEmpty()) return null;

        if (s.length() >= 2 && s.startsWith("\"") && s.endsWith("\"")) {
            s = s.substring(1, s.length() - 1).trim();
        }
        if (s.length() >= 2 && s.startsWith("'") && s.endsWith("'")) {
            s = s.substring(1, s.length() - 1).trim();
        }

        // valeurs bool style "yes" => auto
        if ("yes".equalsIgnoreCase(s) || "true".equalsIgnoreCase(s) || "1".equals(s)) {
            return null;
        }

        return s.isEmpty() ? null : s;
    }
}
