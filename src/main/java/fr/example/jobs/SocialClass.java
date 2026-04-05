package fr.example.jobs;

public enum SocialClass {
    SUPERIOR_CLASS,
    MIDDLE_CLASS,
    INFERIOR_CLASS;

    public static SocialClass from(String raw) {
        if (raw == null) return INFERIOR_CLASS;
        String s = raw.trim().toLowerCase();

        return switch (s) {
            case "superior_class", "upper_class", "classe_superieure", "classe_supérieure" -> SUPERIOR_CLASS;
            case "middle_class", "classe_moyenne" -> MIDDLE_CLASS;
            case "inferior_class", "lower_class", "classe_inferieure", "classe_inférieure" -> INFERIOR_CLASS;
            default -> INFERIOR_CLASS;
        };
    }
}
