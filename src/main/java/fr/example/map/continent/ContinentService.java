package fr.example.map.continent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public final class ContinentService {

    private static final Map<String, ContinentData> CONTINENTS =
            new HashMap<>();

    private static boolean loaded = false;

    private ContinentService() {}

    public static void loadAll() {

        if (loaded) return;

        File file =
                new File("resources_ldn/map/continents.json");

        if (!file.exists()) {
            throw new RuntimeException(
                    "continents.json introuvable"
            );
        }

        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(file);

            JsonNode node = root.get("continents");
            Iterator<Map.Entry<String, JsonNode>> it =
                    node.fields();

            while (it.hasNext()) {
                Map.Entry<String, JsonNode> e = it.next();
                JsonNode c = e.getValue();

                ContinentData data =
                        new ContinentData(
                                c.get("id").asText(),
                                c.get("name").asText(),
                                c.get("adjective").asText(),
                                c.get("color").asText()
                        );

                CONTINENTS.put(data.getId(), data);
            }

            loaded = true;

        } catch (Exception e) {
            throw new RuntimeException(
                    "Erreur chargement continents", e
            );
        }
    }

    public static ContinentData get(String id) {
        if (!loaded) loadAll();
        return CONTINENTS.get(id);
    }
}
