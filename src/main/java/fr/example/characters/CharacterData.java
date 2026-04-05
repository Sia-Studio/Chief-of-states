package fr.example.characters;

import javax.swing.*;
import java.util.List;

public class CharacterData {

    private final String id;
    private final String firstName;
    private final String middleName;
    private final String lastName;
    private final String gender;

    private final ImageIcon portrait;

    private final String country;
    private final String party;

    private final List<String> roles;
    private final List<String> traits;

    private final int age;
    private final double popularity;
    private final String biography;

    public CharacterData(
            String id,
            String firstName,
            String middleName,
            String lastName,
            String gender,
            ImageIcon portrait,
            String country,
            String party,
            List<String> roles,
            List<String> traits,
            int age,
            double popularity,
            String biography
    ) {
        this.id = id;
        this.firstName = safe(firstName);
        this.middleName = safe(middleName);
        this.lastName = safe(lastName);
        this.gender = gender;
        this.portrait = portrait;
        this.country = country;
        this.party = party;
        this.roles = roles;
        this.traits = traits;
        this.age = age;
        this.popularity = popularity;
        this.biography = biography;
    }

    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }

    public String getId() {
        return id;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getMiddleName() {
        return middleName;
    }

    public boolean hasMiddleName() {
        return middleName != null && !middleName.isBlank();
    }

    public String getLastName() {
        return lastName;
    }

    /**
     * ✅ Nom complet runtime/GUI
     */
    public String getFullName() {
        StringBuilder sb = new StringBuilder();

        if (!firstName.isBlank()) {
            sb.append(firstName);
        }

        if (!middleName.isBlank()) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(middleName);
        }

        if (!lastName.isBlank()) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(lastName);
        }

        return sb.toString().trim();
    }

    /**
     * ✅ UTILISÉ PAR LE GUI
     * Compat legacy : getName() reste disponible
     */
    public String getName() {
        return getFullName();
    }

    public ImageIcon getPortrait() {
        return portrait;
    }

    /**
     * ✅ UTILISÉ PAR LE GUI (OpenGL)
     * Retourne TOUJOURS un chemin relatif à resources_ldn/
     */
    public String getPortraitTexture() {
        if (portrait == null) return null;
        return portrait.getDescription();
    }

    public String getCountry() {
        return country;
    }

    /**
     * Personnage générique = utilisable partout
     */
    public boolean isGeneric() {
        return "ANY".equalsIgnoreCase(country);
    }

    public String getParty() {
        return party;
    }

    public List<String> getRoles() {
        return roles;
    }

    public List<String> getTraits() {
        return traits;
    }

    public int getAge() {
        return age;
    }

    public double getPopularity() {
        return popularity;
    }

    public String getBiography() {
        return biography;
    }
}