package fr.example.characters;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.swing.ImageIcon;
import java.io.File;
import java.util.*;

/**
 * Service central de chargement des personnages (JSON).
 *
 * - Charge tous les personnages définis
 * - Ne génère RIEN
 * - Les génériques sont créés ailleurs
 */
public final class CharacterService {

    private static final ObjectMapper mapper = new ObjectMapper();

    private static final Map<String, CharacterData> CHARACTERS_BY_ID =
            new LinkedHashMap<>();

    private static boolean loaded = false;

    private CharacterService() {}

    // =================================================
    // LOAD ALL
    // =================================================
    public static Map<String, CharacterData> loadAllCharacters() {

        Map<String, CharacterData> all = new LinkedHashMap<>();

        File folder = new File("resources_ldn/characters");
        if (!folder.exists()) {
            System.err.println(
                    "❌ Dossier personnages introuvable : resources_ldn/characters"
            );
            return all;
        }

        File[] files = folder.listFiles((d, n) -> n.endsWith(".json"));
        if (files == null) return all;

        Arrays.sort(files, Comparator.comparing(File::getName, String.CASE_INSENSITIVE_ORDER));

        for (File file : files) {
            try {
                JsonNode root = mapper.readTree(file);

                if (root.has("characters")) {
                    for (JsonNode n : root.get("characters")) {
                        loadOneCharacter(n, all);
                    }
                }
                else if (root.isArray()) {
                    for (JsonNode n : root) {
                        loadOneCharacter(n, all);
                    }
                }
                else {
                    loadOneCharacter(root, all);
                }

            } catch (Exception e) {
                System.err.println(
                        "⚠ Erreur lecture fichier personnages : " + file.getName()
                );
                e.printStackTrace();
            }
        }

        CHARACTERS_BY_ID.clear();
        CHARACTERS_BY_ID.putAll(all);
        loaded = true;

        return all;
    }

    public static void loadAll() {
        loadAllCharacters();
    }

    // =================================================
    // ACCESS
    // =================================================
    public static CharacterData getById(String id) {
        if (!loaded) loadAllCharacters();
        return CHARACTERS_BY_ID.get(id);
    }

    public static Collection<CharacterData> getAll() {
        if (!loaded) loadAllCharacters();
        return CHARACTERS_BY_ID.values();
    }

    // =================================================
    // LOAD FOR COUNTRY
    // =================================================
    public static List<CharacterData> loadForCountry(String countryId) {

        if (!loaded) {
            loadAllCharacters();
        }

        List<CharacterData> list = new ArrayList<>();

        for (CharacterData c : CHARACTERS_BY_ID.values()) {

            String cCountry = c.getCountry();

            if ("ANY".equalsIgnoreCase(cCountry)
                    || countryId.equalsIgnoreCase(cCountry)) {
                list.add(c);
            }
        }

        return list;
    }

    // =================================================
    // PARSE ONE
    // =================================================
    private static void loadOneCharacter(
            JsonNode root,
            Map<String, CharacterData> map
    ) {
        try {
            String id = root.path("id").asText();
            if (id == null || id.isBlank()) return;

            ImageIcon portrait = loadPortrait(root);

            CharacterData data = new CharacterData(
                    id,
                    root.path("first_name").asText(""),
                    root.path("middle_name").asText(""),
                    root.path("last_name").asText(""),
                    root.path("gender").asText(),
                    portrait,
                    root.path("country").asText("ANY"),
                    root.path("party").asText(null),
                    readList(root, "roles"),
                    readList(root, "traits"),
                    root.path("age").asInt(0),
                    root.path("popularity").asDouble(0.0),
                    root.path("biography").asText("")
            );

            map.put(id, data);

        } catch (Exception e) {
            System.err.println("❌ Erreur parsing personnage JSON");
            e.printStackTrace();
        }
    }

    private static List<String> readList(JsonNode node, String field) {
        List<String> list = new ArrayList<>();
        if (node.has(field) && node.get(field).isArray()) {
            for (JsonNode n : node.get(field)) {
                list.add(n.asText());
            }
        }
        return list;
    }

    private static ImageIcon loadPortrait(JsonNode root) {

        if (!root.has("portrait")) return null;

        String path = root.get("portrait").asText();
        if (path == null || path.isBlank()) return null;

        File file = new File("resources_ldn/" + path);
        if (!file.exists()) return null;

        ImageIcon icon = new ImageIcon(file.getAbsolutePath());
        icon.setDescription(path); // chemin GUI OpenGL
        return icon;
    }
}