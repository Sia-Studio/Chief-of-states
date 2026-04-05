package fr.example.diplomacy;

public final class PlayerCountry {

    private static String id;

    private PlayerCountry() {}

    public static void setId(String countryId) {
        id = countryId;
    }

    public static String getId() {
        return id;
    }
}
