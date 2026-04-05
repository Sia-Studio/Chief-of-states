// file: src/main/java/fr/example/laws/LawInstitutionRoleEffectApplier.java
package fr.example.laws;

import fr.example.characters.CharacterRoleKeys;
import fr.example.game.country.CountryRuntime;

import java.util.Map;

public final class LawInstitutionRoleEffectApplier {

    private LawInstitutionRoleEffectApplier() {}

    public static void apply(CountryRuntime country, Law law) {
        if (country == null || law == null) return;

        Map<String, Object> eff = law.getEffect();
        if (eff == null || eff.isEmpty()) return;

        boolean hasRepresentationRole = false;
        for (String role : CharacterRoleKeys.REPRESENTATION_ROLES) {
            if (eff.containsKey(role)) {
                hasRepresentationRole = true;
                break;
            }
        }

        // =================================================
        // REPRESENTATION
        // Si la loi touche au moins un rôle de représentation,
        // on reset tout le groupe puis on applique la loi.
        // =================================================
        if (hasRepresentationRole) {
            country.clearRepresentationInstitutionRoles();

            for (String role : CharacterRoleKeys.REPRESENTATION_ROLES) {
                if (!eff.containsKey(role)) continue;

                boolean enabled = parseBoolLike(eff.get(role));
                country.setInstitutionRole(role, enabled);

                System.out.println("[LAW ROLE][REP] law=" + law.getId()
                        + " role=" + role
                        + " enabled=" + enabled);
            }
        }

        // =================================================
        // EXECUTIVE
        // Pour l'instant : PM uniquement
        // On ne reset pas tout si absent ; on applique seulement
        // si la clé est présente.
        // =================================================
        if (eff.containsKey(CharacterRoleKeys.PM)) {
            boolean enabled = parseBoolLike(eff.get(CharacterRoleKeys.PM));
            country.setInstitutionRole(CharacterRoleKeys.PM, enabled);

            System.out.println("[LAW ROLE][EXEC] law=" + law.getId()
                    + " role=" + CharacterRoleKeys.PM
                    + " enabled=" + enabled);
        }
    }

    private static boolean parseBoolLike(Object raw) {
        if (raw == null) return false;

        if (raw instanceof Boolean b) {
            return b;
        }

        String s = String.valueOf(raw).trim();
        if (s.isEmpty()) return false;

        s = stripQuotes(s).trim();

        return "yes".equalsIgnoreCase(s)
                || "true".equalsIgnoreCase(s)
                || "1".equals(s)
                || "on".equalsIgnoreCase(s);
    }

    private static String stripQuotes(String s) {
        if (s == null) return null;
        String t = s.trim();
        if (t.length() >= 2) {
            if ((t.startsWith("\"") && t.endsWith("\"")) || (t.startsWith("'") && t.endsWith("'"))) {
                return t.substring(1, t.length() - 1).trim();
            }
        }
        return t;
    }
}