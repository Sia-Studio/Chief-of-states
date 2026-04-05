// file: src/main/java/fr/example/government/ExecutiveSystemType.java
package fr.example.government;

import java.util.Locale;

public enum ExecutiveSystemType {
    ABSOLUTE,
    ABSOLUTE_DIRECT,
    PARLIAMENTARY,
    PRESIDENTIAL,
    ANARCHIC,
    COUNCIL_SYSTEM,
    FARMER_VOTE;

    public static ExecutiveSystemType fromIdOrNull(String raw) {
        String s = normalize(raw);
        if (s == null) return null;

        return switch (s) {
            case "absolute", "absolu" -> ABSOLUTE;
            case "absolute_direct", "absolu_direct", "direct_absolute" -> ABSOLUTE_DIRECT;
            case "parliamentary", "parlementaire" -> PARLIAMENTARY;
            case "presidential", "presidentiel" -> PRESIDENTIAL;
            case "anarchic", "anarchique" -> ANARCHIC;
            case "council_system", "council", "systeme_des_conseils", "conseils" -> COUNCIL_SYSTEM;
            case "farmer_vote", "vote_fermier", "farmers_vote" -> FARMER_VOTE;
            default -> null;
        };
    }

    private static String normalize(String raw) {
        if (raw == null) return null;
        String s = raw.trim();
        if (s.isEmpty()) return null;

        s = s.toLowerCase(Locale.ROOT);
        s = s.replace("\"", "").replace("'", "");
        s = s.replace("exec_", "");
        s = s.replace("executive_", "");
        s = s.replace("executive.", "");
        s = s.trim();
        s = s.replace('-', '_').replace(' ', '_');
        return s;
    }
}