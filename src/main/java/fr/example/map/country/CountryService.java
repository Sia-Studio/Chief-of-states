// file: src/main/java/fr/example/map/country/CountryService.java
package fr.example.map.country;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.swing.ImageIcon;
import java.io.File;
import java.nio.file.*;
import java.util.*;

/**
 * CountryService — COS WM
 *
 * Règles :
 * - On N'UTILISE PLUS name pour l'affichage (affichage = traduction de l'ID)
 * - On N'UTILISE PLUS flag dans le JSON
 *   => flagPath = "textures/flags/DRP_<ID>.png"
 * - On N'UTILISE PLUS roles dans le JSON pays
 *   => les rôles sont pilotés par les lois
 *
 * ✅ PATCH STARTUP PARALLEL SAFE :
 * - build local puis publication atomique
 * - lecture registry via snapshot volatile
 */
public final class CountryService {

    private static final Path ROOT =
            Paths.get("resources_ldn", "countries");

    private static final ObjectMapper MAPPER =
            new ObjectMapper();

    /**
     * Registry publiée atomiquement.
     * Toujours remplacer la référence entière, ne jamais clear/remplir en place.
     */
    private static volatile Map<String, CountryData> REGISTRY =
            Collections.emptyMap();

    private CountryService() {}

    public static List<CountryData> loadAll() {

        if (!Files.isDirectory(ROOT)) {
            throw new RuntimeException("countries/ directory missing: " + ROOT);
        }

        List<CountryData> out = new ArrayList<>();
        Map<String, CountryData> localRegistry = new LinkedHashMap<>();

        try (var s = Files.list(ROOT)) {
            s.filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".json"))
                    .sorted(Comparator.comparing(Path::toString))
                    .forEach(p -> {
                        CountryData data = loadOne(p.toFile());
                        if (data != null) {
                            localRegistry.put(data.getId(), data);
                            out.add(data);
                        }
                    });
        } catch (Exception e) {
            throw new RuntimeException("Failed to load countries", e);
        }

        REGISTRY = Collections.unmodifiableMap(localRegistry);

        System.out.println("[COUNTRIES] Loaded " + out.size() + " countries");
        return Collections.unmodifiableList(new ArrayList<>(out));
    }

    private static CountryData loadOne(File file) {

        try {
            JsonNode root = MAPPER.readTree(file);

            String id = text(root, "id");
            if (id == null || id.isBlank()) {
                System.err.println("[COUNTRIES] Missing id in " + file.getName());
                return null;
            }
            id = id.trim();

            String rawName = optText(root, "name");

            String hexa = optText(root, "hexa");
            int capital = root.path("capital").asInt(0);
            String rulingParty = optText(root, "ruling_party");
            String culture = optText(root, "culture");

            // compat legacy
            String titleId = optText(root, "title");

            // nouveau format multi-titles
            List<String> titleIds = new ArrayList<>();
            JsonNode titlesNode = root.get("titles");
            if (titlesNode != null && !titlesNode.isNull()) {
                if (titlesNode.isArray()) {
                    for (JsonNode n : titlesNode) {
                        String v = n != null ? n.asText(null) : null;
                        if (v != null && !v.isBlank()) {
                            titleIds.add(v.trim());
                        }
                    }
                } else if (titlesNode.isTextual()) {
                    String v = titlesNode.asText(null);
                    if (v != null && !v.isBlank()) {
                        titleIds.add(v.trim());
                    }
                } else {
                    System.err.println("[COUNTRIES] Field 'titles' must be an array or string in " + file.getName());
                }
            }

            List<String> characters = new ArrayList<>();
            JsonNode chars = root.path("characters");
            if (chars.isArray()) {
                for (JsonNode n : chars) {
                    String v = n.asText(null);
                    if (v != null && !v.isBlank()) {
                        characters.add(v.trim());
                    }
                }
            }

            Map<String, String> startingLaws = new LinkedHashMap<>();
            JsonNode lawsNode = root.path("laws");
            if (lawsNode.isObject()) {
                lawsNode.fields().forEachRemaining(e -> {
                    String slotId = e.getKey();
                    String lawId = e.getValue() != null ? e.getValue().asText(null) : null;

                    if (slotId == null || slotId.isBlank()) return;
                    if (lawId == null || lawId.isBlank()) return;

                    startingLaws.put(slotId.trim(), lawId.trim());
                });
            }

            String flagPath = buildFlagPath(id);
            ImageIcon icon = loadFlagIcon(flagPath);

            return new CountryData(
                    id,
                    rawName,
                    hexa,
                    capital,
                    rulingParty,
                    culture,
                    titleId,
                    titleIds,
                    flagPath,
                    icon,
                    characters,
                    startingLaws
            );

        } catch (Exception e) {
            throw new RuntimeException("Failed to parse country: " + file.getName(), e);
        }
    }

    public static CountryData getById(String id) {
        if (id == null) return null;
        return REGISTRY.get(id);
    }

    public static String buildFlagPath(String countryId) {
        return "textures/flags/DRP_" + countryId + ".png";
    }

    private static ImageIcon loadFlagIcon(String flagPath) {
        if (flagPath == null || flagPath.isBlank()) return new ImageIcon();
        Path p = Paths.get("resources_ldn").resolve(flagPath);
        if (!Files.exists(p)) {
            System.err.println("[COUNTRIES] Missing flag: " + p);
            return new ImageIcon();
        }
        return new ImageIcon(p.toString());
    }

    public static Map<String, Integer> buildOwnerColors() {
        Map<String, Integer> out = new HashMap<>();
        Map<String, CountryData> snapshot = REGISTRY;

        for (CountryData c : snapshot.values()) {
            int argb = parseHexaToARGB(c.getHexa());
            out.put(c.getId(), argb);
        }

        return out;
    }

    private static int parseHexaToARGB(String hexa) {
        if (hexa == null || hexa.isBlank()) {
            return 0xFF777777;
        }
        String h = hexa.trim();
        if (h.startsWith("#")) h = h.substring(1);
        if (h.length() != 6) return 0xFF777777;

        try {
            int rgb = Integer.parseInt(h, 16);
            return 0xFF000000 | rgb;
        } catch (Exception e) {
            return 0xFF777777;
        }
    }

    private static String text(JsonNode root, String field) {
        JsonNode n = root.get(field);
        return n != null ? n.asText(null) : null;
    }

    private static String optText(JsonNode root, String field) {
        String v = text(root, field);
        return v != null ? v : null;
    }
}