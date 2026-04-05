package fr.example.json;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;

public final class CountryJsonLoader {

    private static final ObjectMapper MAPPER =
            new ObjectMapper();

    private CountryJsonLoader() {}

    public static JsonNode load(String countryId) {

        if (countryId == null || countryId.isBlank()) {
            throw new IllegalArgumentException("countryId is null or blank");
        }

        File file = new File(
                "resources_ldn/countries/" + countryId + ".json"
        );

        if (!file.exists()) {
            throw new RuntimeException(
                    "Country JSON not found: " + file.getPath()
            );
        }

        try {
            return MAPPER.readTree(file);
        } catch (Exception e) {
            throw new RuntimeException(
                    "Failed to load country JSON: " + countryId,
                    e
            );
        }
    }
}
