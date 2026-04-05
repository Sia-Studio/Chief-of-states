// file: src/main/java/fr/example/characters/CharacterRoleKeys.java
package fr.example.characters;

import java.util.LinkedHashSet;
import java.util.Set;

public final class CharacterRoleKeys {

    private CharacterRoleKeys() {}

    // Toujours actif
    public static final String ADVISOR = "advisor";

    // Représentation
    public static final String MONARCH = "monarch";
    public static final String HEIR = "heir";
    public static final String PRESIDENT = "president";
    public static final String REPRESENTANT = "representant";
    public static final String GENERAL_SECRETARY = "general_secretary";
    public static final String DICTATOR = "dictator";
    public static final String CARDINAL = "cardinal";

    // Exécutif
    public static final String PM = "pm";

    // Autre
    public static final String PARTY_LEADER = "party_leader";

    public static final Set<String> REPRESENTATION_ROLES = Set.of(
            MONARCH,
            HEIR,
            PRESIDENT,
            REPRESENTANT,
            GENERAL_SECRETARY,
            DICTATOR,
            CARDINAL
    );

    public static final Set<String> EXECUTIVE_ROLES = Set.of(
            PM
    );

    public static final Set<String> INSTITUTION_ROLES = buildInstitutionRoles();

    private static Set<String> buildInstitutionRoles() {
        LinkedHashSet<String> out = new LinkedHashSet<>();
        out.addAll(REPRESENTATION_ROLES);
        out.addAll(EXECUTIVE_ROLES);
        out.add(ADVISOR);
        return Set.copyOf(out);
    }

    public static boolean isRepresentationRole(String role) {
        return role != null && REPRESENTATION_ROLES.contains(role);
    }

    public static boolean isExecutiveRole(String role) {
        return role != null && EXECUTIVE_ROLES.contains(role);
    }

    public static boolean isInstitutionRole(String role) {
        return role != null && INSTITUTION_ROLES.contains(role);
    }
}