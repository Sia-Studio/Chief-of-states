// file: src/main/java/fr/example/culture/CultureService.java
package fr.example.culture;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.example.map.country.CountryData;

import java.io.File;
import java.util.*;

/**
 * Service central des cultures.
 *
 * Source : resources_ldn/cultures.json
 */
public final class CultureService {

    public static final String GENERIC_CULTURE_ID = "GENERIC_CULTURE";

    private static final Map<String, CultureData> CULTURES =
            new LinkedHashMap<>();

    private static boolean loaded = false;

    private CultureService() {}

    // =================================================
    // LOAD
    // =================================================
    public static void loadAll() {

        if (loaded) return;

        File file = new File("resources_ldn/cultures.json");
        if (!file.exists()) {
            throw new IllegalStateException("cultures.json introuvable");
        }

        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(file);
            JsonNode culturesNode = root.get("cultures");
            if (culturesNode == null || !culturesNode.isObject()) {
                throw new IllegalStateException("cultures.json: node 'cultures' manquant/invalid");
            }

            Iterator<Map.Entry<String, JsonNode>> it = culturesNode.fields();

            while (it.hasNext()) {
                Map.Entry<String, JsonNode> e = it.next();
                JsonNode c = e.getValue();

                String id = c.path("id").asText(e.getKey());

                // ✅ NEW
                String gfxCiv = c.path("graphical_civilian_culture").asText("");
                if (gfxCiv.isBlank()) gfxCiv = id;

                String gfxMil = c.path("graphical_military_culture").asText("");
                if (gfxMil.isBlank()) gfxMil = id;

                CultureData data = new CultureData(
                        id,
                        c.path("name").asText(e.getKey()),
                        c.path("continent_culture").asText("GENERIC"),
                        c.path("heritage").asText("NONE"),
                        c.path("proto_culture").asText("NONE"),
                        c.path("description").asText(""),
                        gfxCiv,
                        gfxMil
                );

                CULTURES.put(data.getId(), data);
            }

            if (!CULTURES.containsKey(GENERIC_CULTURE_ID)) {
                throw new IllegalStateException(
                        "GENERIC_CULTURE manquant dans cultures.json"
                );
            }

            loaded = true;

        } catch (Exception e) {
            throw new RuntimeException("Erreur chargement cultures", e);
        }
    }

    // =================================================
    // ACCESS SIMPLE
    // =================================================
    public static CultureData get(String id) {

        if (!loaded) loadAll();

        if (id == null || id.isBlank()) {
            return CULTURES.get(GENERIC_CULTURE_ID);
        }

        return CULTURES.getOrDefault(
                id,
                CULTURES.get(GENERIC_CULTURE_ID)
        );
    }

    // =================================================
    // CASCADE
    // =================================================
    public static List<CultureData> resolveCascade(String id) {

        if (!loaded) loadAll();

        List<CultureData> chain = new ArrayList<>();
        Set<String> visited = new HashSet<>();

        String current = id;

        while (current != null && !visited.contains(current)) {

            visited.add(current);

            CultureData c = CULTURES.get(current);
            if (c == null) break;

            chain.add(c);

            if (!"NONE".equalsIgnoreCase(c.getHeritage())) {
                current = c.getHeritage();
            }
            else if (!"NONE".equalsIgnoreCase(c.getProtoCulture())) {
                current = c.getProtoCulture();
            }
            else {
                break;
            }
        }

        CultureData generic = CULTURES.get(GENERIC_CULTURE_ID);
        if (!chain.contains(generic)) {
            chain.add(generic);
        }

        return chain;
    }

    // =================================================
    // COUNTRY HELPER
    // =================================================
    public static String resolveForCountry(CountryData country) {

        if (country == null) {
            return GENERIC_CULTURE_ID;
        }

        try {
            var m = country.getClass().getMethod("getCulture");
            Object value = m.invoke(country);
            if (value instanceof String s && !s.isBlank()) {
                return s;
            }
        } catch (Exception ignored) {}

        return GENERIC_CULTURE_ID;
    }

    // =================================================
    // ✅ NEW: GRAPHICAL HELPERS
    // =================================================
    public static String resolveGraphicalCivilianForCountry(CountryData country) {
        String base = resolveForCountry(country);
        return get(base).getGraphicalCivilianCulture();
    }

    public static String resolveGraphicalMilitaryForCountry(CountryData country) {
        String base = resolveForCountry(country);
        return get(base).getGraphicalMilitaryCulture();
    }
}