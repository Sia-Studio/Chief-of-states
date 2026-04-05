package fr.example.laws;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.example.json.JsonUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public final class LawCategoriesLoader {

    private static final Path FILE =
            Path.of("resources_ldn", "laws", "law_categories.json");

    private static final ObjectMapper MAPPER =
            new ObjectMapper();

    private LawCategoriesLoader() {}

    public static Map<String, List<String>> load() {

        Map<String, List<String>> out = new LinkedHashMap<>();

        try {
            JsonNode root =
                    MAPPER.readTree(Files.readString(FILE));

            Iterator<String> fields =
                    root.fieldNames();

            while (fields.hasNext()) {

                String categoryId = fields.next();

                List<String> slots =
                        JsonUtils.readStringList(
                                root,
                                categoryId
                        );

                out.put(categoryId, slots);

                System.out.println(
                        "[LAWS][CATEGORY] "
                                + categoryId
                                + " slots=" + slots
                );
            }

            System.out.println(
                    "[LAWS][CATEGORY] Total categories = "
                            + out.size()
            );

        } catch (Exception e) {
            throw new RuntimeException(
                    "Failed to load law categories", e
            );
        }

        return out;
    }
}
