package fr.example.effects.impl;

import fr.example.effects.Effect;
import fr.example.effects.EffectContext;
import fr.example.game.country.CountryRuntime;
import fr.example.laws.national.NationalLawService;

public final class AddNationalLawEffect implements Effect {

    private final String lawIdRaw;

    public AddNationalLawEffect(String lawId) {
        this.lawIdRaw = lawId;
    }

    @Override
    public void apply(EffectContext ctx) {

        if (ctx == null) {
            System.out.println("[EFFECT][NATIONAL_LAWS][ADD] ctx=null -> skip");
            return;
        }

        CountryRuntime country = ctx.getCountry();
        if (country == null) {
            System.out.println("[EFFECT][NATIONAL_LAWS][ADD] country=null -> skip lawId=" + lawIdRaw);
            return;
        }

        String lawId = sanitizeId(lawIdRaw);
        if (lawId == null || lawId.isBlank()) {
            System.out.println("[EFFECT][NATIONAL_LAWS][ADD] invalid lawIdRaw=" + lawIdRaw + " -> skip country=" + country.getId());
            return;
        }

        System.out.println("[EFFECT][NATIONAL_LAWS][ADD] country=" + country.getId() + " lawId=" + lawId);

        NationalLawService.add(country, lawId);

        System.out.println("[EFFECT][NATIONAL_LAWS][ADD][DONE] country=" + country.getId() + " lawId=" + lawId);
    }

    private static String sanitizeId(String raw) {
        if (raw == null) return null;
        String s = raw.trim();

        // retire guillemets si présents
        if (s.length() >= 2 && s.startsWith("\"") && s.endsWith("\"")) {
            s = s.substring(1, s.length() - 1).trim();
        }

        // retire quotes simples
        if (s.length() >= 2 && s.startsWith("'") && s.endsWith("'")) {
            s = s.substring(1, s.length() - 1).trim();
        }

        return s;
    }
}