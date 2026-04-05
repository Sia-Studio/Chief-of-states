package fr.example.map;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;

public class CountryLoader {

    private static final String RESOURCES_ROOT = "resources_ldn/countries/";

    /** Lit un pays depuis un fichier JSON (legacy). */
    public static Country loadCountry(String countryId) throws Exception {

        File file = new File(RESOURCES_ROOT + countryId + ".json");

        if (!file.exists()) {
            throw new RuntimeException("Fichier introuvable : " + file.getAbsolutePath());
        }

        ObjectMapper mapper = new ObjectMapper();
        return mapper.readValue(file, Country.class);
    }
}
