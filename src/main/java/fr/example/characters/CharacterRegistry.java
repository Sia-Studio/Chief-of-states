package fr.example.characters;

import java.util.*;

/**
 * Registre runtime des personnages actifs.
 */
public final class CharacterRegistry {

    private static final Map<String, Map<String, CharacterData>> BY_COUNTRY =
            new HashMap<>();

    private static final Map<String, CharacterData> BY_ID =
            new HashMap<>();

    private CharacterRegistry() {}

    // =================================================
    // REGISTER
    // =================================================
    public static void register(
            String countryId,
            CharacterData character
    ) {
        if (countryId == null || character == null) return;

        BY_COUNTRY
                .computeIfAbsent(countryId, k -> new LinkedHashMap<>())
                .put(character.getId(), character);

        BY_ID.put(character.getId(), character);
    }

    // =================================================
    // ACCESS
    // =================================================
    public static Collection<CharacterData> getForCountry(
            String countryId
    ) {
        return BY_COUNTRY
                .getOrDefault(countryId, Map.of())
                .values();
    }

    public static CharacterData getById(String id) {
        return BY_ID.get(id);
    }

    // =================================================
    // ROLES
    // =================================================
    public static List<CharacterData> getForRole(
            String countryId,
            String role
    ) {
        List<CharacterData> result = new ArrayList<>();

        for (CharacterData c : getForCountry(countryId)) {
            if (c.getRoles() != null && c.getRoles().contains(role)) {
                result.add(c);
            }
        }

        return result;
    }

    public static CharacterData getSingleForRole(
            String countryId,
            String role
    ) {
        List<CharacterData> list =
                getForRole(countryId, role);

        return list.isEmpty() ? null : list.get(0);
    }

    // =================================================
    // RESET
    // =================================================
    public static void clearCountry(String countryId) {

        Map<String, CharacterData> removed =
                BY_COUNTRY.remove(countryId);

        if (removed != null) {
            for (String id : removed.keySet()) {
                BY_ID.remove(id);
            }
        }
    }

    public static void clearAll() {
        BY_COUNTRY.clear();
        BY_ID.clear();
    }
}
