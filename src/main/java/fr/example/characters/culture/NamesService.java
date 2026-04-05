package fr.example.characters.culture;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.example.culture.CultureData;
import fr.example.culture.CultureService;

import java.io.File;
import java.util.*;

/**
 * Service de noms avec résolution par cascade culturelle.
 */
public final class NamesService {

    private static final Map<String, NamesPool> POOLS =
            new HashMap<>();

    private static boolean loaded = false;

    private NamesService() {}

    // =================================================
    // LOAD
    // =================================================
    public static void loadAll() {

        if (loaded) return;

        File file = new File("resources_ldn/names.json");
        if (!file.exists()) {
            throw new RuntimeException("names.json introuvable");
        }

        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(file);
            JsonNode cultures = root.get("cultures");

            Iterator<Map.Entry<String, JsonNode>> it =
                    cultures.fields();

            while (it.hasNext()) {
                Map.Entry<String, JsonNode> e = it.next();
                JsonNode c = e.getValue();

                NamesPool pool =
                        new NamesPool(
                                readList(c, "male_first_names"),
                                readList(c, "female_first_names"),
                                readList(c, "last_names")
                        );

                POOLS.put(e.getKey(), pool);
            }

            loaded = true;

        } catch (Exception e) {
            throw new RuntimeException(
                    "Erreur chargement names.json", e
            );
        }
    }

    // =================================================
    // API CASCADE
    // =================================================
    public static NamesPool getForCultureCascade(
            String cultureId
    ) {
        if (!loaded) loadAll();

        List<CultureData> chain =
                CultureService.resolveCascade(cultureId);

        for (CultureData c : chain) {
            NamesPool pool = POOLS.get(c.getId());
            if (pool != null) {
                return pool;
            }
        }

        throw new IllegalStateException(
                "Aucun NamesPool trouvé, même GENERIC_CULTURE"
        );
    }

    // =================================================
    // LEGACY (si utilisé ailleurs)
    // =================================================
    public static NamesPool getForCulture(String culture) {
        if (!loaded) loadAll();
        return POOLS.get(culture);
    }

    // =================================================
    // UTIL
    // =================================================
    private static List<String> readList(
            JsonNode node, String key
    ) {
        List<String> list = new ArrayList<>();
        if (!node.has(key)) return list;
        for (JsonNode n : node.get(key)) {
            list.add(n.asText());
        }
        return list;
    }
}
