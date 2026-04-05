package fr.example.characters.portrait;

public final class PortraitData {

    private final String id;
    private final String path;
    private final String gender;
    private final int ageMin;
    private final int ageMax;
    private final String culture;

    public PortraitData(
            String id,
            String path,
            String gender,
            int ageMin,
            int ageMax,
            String culture
    ) {
        this.id = id;
        this.path = path;
        this.gender = gender;
        this.ageMin = ageMin;
        this.ageMax = ageMax;
        this.culture = culture;
    }

    public String getPath() {
        return path;
    }

    public boolean matches(
            String gender,
            int age,
            String culture
    ) {
        return this.gender.equalsIgnoreCase(gender)
                && age >= ageMin
                && age <= ageMax
                && (
                this.culture.equalsIgnoreCase(culture)
                        || "GENERIC".equalsIgnoreCase(this.culture)
        );
    }
}
