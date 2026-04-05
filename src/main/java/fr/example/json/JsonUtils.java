package fr.example.json;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;

public class JsonUtils {

    /**
     * Lecture sécurisée d'une liste de chaînes dans un JsonNode.
     * Exemple JSON :
     * roles: ["president", "advisor"]
     */
    public static List<String> readStringList(JsonNode node, String fieldName) {

        List<String> out = new ArrayList<>();

        if (node == null || !node.has(fieldName))
            return out;

        JsonNode arrayNode = node.get(fieldName);

        if (!arrayNode.isArray())
            return out;

        for (JsonNode item : arrayNode) {
            if (item.isTextual())
                out.add(item.asText());
        }

        return out;
    }
}
