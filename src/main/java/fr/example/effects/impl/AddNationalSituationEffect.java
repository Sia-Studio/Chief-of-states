package fr.example.effects.impl;

import fr.example.effects.Effect;
import fr.example.effects.EffectContext;
import fr.example.game.country.CountryRuntime;
import fr.example.nationalsituation.NationalSituationService;

public final class AddNationalSituationEffect implements Effect {

    private final String situationIdRaw;

    public AddNationalSituationEffect(String situationId) {
        this.situationIdRaw = situationId;
    }

    @Override
    public void apply(EffectContext ctx) {

        if (ctx == null) {
            System.out.println("[EFFECT][NATIONAL_SITUATION][ADD] ctx=null -> skip");
            return;
        }

        CountryRuntime country = ctx.getCountry();
        if (country == null) {
            System.out.println("[EFFECT][NATIONAL_SITUATION][ADD] country=null -> skip situationId=" + situationIdRaw);
            return;
        }

        String situationId = sanitizeId(situationIdRaw);
        if (situationId == null || situationId.isBlank()) {
            System.out.println("[EFFECT][NATIONAL_SITUATION][ADD] invalid situationIdRaw=" + situationIdRaw + " -> skip country=" + country.getId());
            return;
        }

        System.out.println("[EFFECT][NATIONAL_SITUATION][ADD] country=" + country.getId() + " situationId=" + situationId);

        NationalSituationService.add(country, situationId);

        System.out.println("[EFFECT][NATIONAL_SITUATION][ADD][DONE] country=" + country.getId() + " situationId=" + situationId);
    }

    private static String sanitizeId(String raw) {
        if (raw == null) return null;
        String s = raw.trim();

        // retire guillemets si présents
        if (s.length() >= 2 && s.startsWith("\"") && s.endsWith("\"")) {
            s = s.substring(1, s.length() - 1).trim();
        }

        // retire aussi les quotes simples au cas où
        if (s.length() >= 2 && s.startsWith("'") && s.endsWith("'")) {
            s = s.substring(1, s.length() - 1).trim();
        }

        return s;
    }
}
