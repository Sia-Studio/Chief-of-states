package fr.example.laws;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.InputStream;
import java.util.*;

public final class LawJsonLoader {

    private static final ObjectMapper MAPPER =
            new ObjectMapper();

    private LawJsonLoader() {}

    /**
     * Charge law_categories.json
     * format :
     * {
     *   "economy": ["trade_laws"],
     *   "society": ["education_laws"]
     * }
     */
    public static Map<String, List<String>> loadCategories() {

        Map<String, List<String>> out =
                new LinkedHashMap<>();

        try {
            InputStream is =
                    LawJsonLoader.class
                            .getClassLoader()
                            .getResourceAsStream(
                                    "laws/law_categories.json"
                            );

            if (is == null) {
                System.err.println(
                        "[LAWS][ERROR] law_categories.json not found"
                );
                return out;
            }

            JsonNode root = MAPPER.readTree(is);

            root.fields().forEachRemaining(entry -> {

                String categoryId = entry.getKey();
                JsonNode array = entry.getValue();

                List<String> slots = new ArrayList<>();

                if (array.isArray()) {
                    for (JsonNode n : array) {
                        if (n.isTextual())
                            slots.add(n.asText());
                    }
                }

                out.put(categoryId, slots);

                System.out.println(
                        "[LAWS][CATEGORY] "
                                + categoryId
                                + " slots=" + slots
                );
            });

            System.out.println(
                    "[LAWS][CATEGORY] Total categories = "
                            + out.size()
            );

        } catch (Exception e) {
            System.err.println(
                    "[LAWS][ERROR] Failed to load law categories"
            );
            e.printStackTrace();
        }

        return out;
    }
}
