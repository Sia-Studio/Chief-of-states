// file: src/main/java/fr/example/government/RepresentationType.java
package fr.example.government;

import java.util.Locale;

public enum RepresentationType {
    MONARCHY,
    OLIGARCHY,
    REPUBLIC,
    DEMOCRACY,
    DICTATORSHIP,
    THEOCRACY;

    public static RepresentationType fromIdOrNull(String raw) {
        String s = normalize(raw);
        if (s == null) return null;

        return switch (s) {
            case "monarchy" -> MONARCHY;
            case "oligarchy" -> OLIGARCHY;
            case "republic" -> REPUBLIC;
            case "democracy" -> DEMOCRACY;
            case "dictatorship", "dictature" -> DICTATORSHIP;
            case "theocracy", "theocratie" -> THEOCRACY;
            default -> null;
        };
    }

    private static String normalize(String raw) {
        if (raw == null) return null;
        String s = raw.trim();
        if (s.isEmpty()) return null;

        s = s.toLowerCase(Locale.ROOT);
        s = s.replace("\"", "").replace("'", "");
        s = s.replace("rep_", "");
        s = s.replace("representation_", "");
        s = s.replace("representation.", "");
        s = s.trim();
        s = s.replace('-', '_').replace(' ', '_');
        return s;
    }
}