package fr.example.diplomacy;

public enum RelationType {

    ALLY("Alliance"),
    FRIENDLY("Friendly"),
    NEUTRAL("Peace"),
    TENSE("Tense"),
    HOSTILE("Hostile"),
    WAR("War"),

    // 🔥 FUTUR
    PUPPET("Puppet"),
    OVERLORD("Overlord");

    private final String label;

    RelationType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
