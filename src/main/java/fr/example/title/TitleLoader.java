// file: src/main/java/fr/example/title/TitleLoader.java
package fr.example.title;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.example.conditions.AtomicConditionNode;
import fr.example.conditions.ConditionNode;
import fr.example.conditions.LogicalConditionNode;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class TitleLoader {

    private static final Path ROOT =
            Paths.get("resources_ldn", "titles");

    private static final ObjectMapper MAPPER =
            new ObjectMapper();

    private TitleLoader() {}

    public static List<TitleDef> loadAll() {
        List<TitleDef> out = new ArrayList<>();

        if (!Files.isDirectory(ROOT)) {
            System.err.println("[TITLES] Missing directory: " + ROOT);
            return out;
        }

        try (var stream = Files.walk(ROOT)) {
            stream.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".json"))
                    .sorted(Comparator.comparing(Path::toString))
                    .forEach(path -> loadFile(path, out));
        } catch (Exception e) {
            throw new RuntimeException("[TITLES] Failed to load titles", e);
        }

        System.out.println("[TITLES] Loaded " + out.size() + " title defs");
        return out;
    }

    public static void reload() {
        TitleRegistry.setAll(loadAll());
    }

    private static void loadFile(Path path, List<TitleDef> out) {
        try (Reader r = Files.newBufferedReader(path)) {
            JsonNode root = MAPPER.readTree(r);
            if (root == null || root.isNull()) return;

            if (root.isArray()) {
                int idx = 0;
                for (JsonNode n : root) {
                    TitleDef def = parseOne(n, path, idx++);
                    if (def != null) out.add(def);
                }
                return;
            }

            if (root.isObject() && root.has("titles") && root.get("titles").isArray()) {
                int idx = 0;
                for (JsonNode n : root.get("titles")) {
                    TitleDef def = parseOne(n, path, idx++);
                    if (def != null) out.add(def);
                }
                return;
            }

            if (root.isObject()) {
                TitleDef def = parseOne(root, path, 0);
                if (def != null) out.add(def);
            }

        } catch (Exception e) {
            throw new RuntimeException("[TITLES] Failed to parse " + path, e);
        }
    }

    private static TitleDef parseOne(JsonNode node, Path source, int index) {
        if (node == null || !node.isObject()) return null;

        String id = text(node, "id");
        if (id == null || id.isBlank()) {
            id = source.getFileName().toString() + "#" + index;
        }

        List<String> countryIds = readStringList(node.get("country_ids"));

        String representation = text(node, "representation");
        String executive = text(node, "executive");
        String suffrage = text(node, "suffrage");
        String partySystem = text(node, "party_system");

        String governmentLocKey = text(node, "government_loc_key");
        String representationTitleLocKey = text(node, "representation_title_loc_key");
        String executiveTitleLocKey = text(node, "executive_title_loc_key");

        boolean autoApply = node.path("auto_apply").asBoolean(false);
        int priority = node.path("priority").asInt(0);

        ConditionNode conditions = parseConditionNode(node.get("conditions"));

        return new TitleDef(
                id,
                countryIds,
                representation,
                executive,
                suffrage,
                partySystem,
                governmentLocKey,
                representationTitleLocKey,
                executiveTitleLocKey,
                autoApply,
                priority,
                conditions
        );
    }

    private static ConditionNode parseConditionNode(JsonNode node) {
        if (node == null || node.isNull()) return null;
        if (!node.isObject()) return null;

        if (node.has("and") && node.get("and").isArray()) {
            List<ConditionNode> children = new ArrayList<>();
            for (JsonNode child : node.get("and")) {
                ConditionNode parsed = parseConditionNode(child);
                if (parsed != null) children.add(parsed);
            }
            return new LogicalConditionNode(LogicalConditionNode.Type.AND, children);
        }

        if (node.has("or") && node.get("or").isArray()) {
            List<ConditionNode> children = new ArrayList<>();
            for (JsonNode child : node.get("or")) {
                ConditionNode parsed = parseConditionNode(child);
                if (parsed != null) children.add(parsed);
            }
            return new LogicalConditionNode(LogicalConditionNode.Type.OR, children);
        }

        if (node.has("not")) {
            List<ConditionNode> children = new ArrayList<>();
            ConditionNode parsed = parseConditionNode(node.get("not"));
            if (parsed != null) children.add(parsed);
            return new LogicalConditionNode(LogicalConditionNode.Type.NOT, children);
        }

        List<String> keys = new ArrayList<>();
        node.fieldNames().forEachRemaining(keys::add);

        if (keys.isEmpty()) return null;

        if (keys.size() == 1) {
            String key = keys.get(0);
            String value = scalarToString(node.get(key));
            return new AtomicConditionNode(key, value);
        }

        List<ConditionNode> atoms = new ArrayList<>();
        for (String key : keys) {
            atoms.add(new AtomicConditionNode(key, scalarToString(node.get(key))));
        }
        return new LogicalConditionNode(LogicalConditionNode.Type.AND, atoms);
    }

    private static List<String> readStringList(JsonNode node) {
        List<String> out = new ArrayList<>();
        if (node == null || node.isNull()) return out;

        if (node.isArray()) {
            for (JsonNode n : node) {
                String v = scalarToString(n);
                if (v != null && !v.isBlank()) out.add(v.trim());
            }
            return out;
        }

        String single = scalarToString(node);
        if (single != null && !single.isBlank()) {
            out.add(single.trim());
        }
        return out;
    }

    private static String text(JsonNode root, String field) {
        if (root == null || field == null) return null;
        JsonNode n = root.get(field);
        return scalarToString(n);
    }

    private static String scalarToString(JsonNode n) {
        if (n == null || n.isNull()) return null;
        if (n.isTextual()) return n.asText();
        if (n.isNumber() || n.isBoolean()) return n.asText();
        return n.toString();
    }
}