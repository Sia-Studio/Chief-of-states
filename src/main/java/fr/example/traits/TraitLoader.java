package fr.example.traits;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.example.ministry.MinistryType;
import fr.example.modifier.ModifierKeyMode;

import java.io.IOException;
import java.nio.file.*;
import java.util.Iterator;
import java.util.Map;

public final class TraitLoader {

    private static final Path TRAITS_DIR =
            Paths.get("resources_ldn", "traits");

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private TraitLoader() {}

    public static void loadAll() {

        TraitRegistry.clear();

        if (!Files.exists(TRAITS_DIR)) {
            System.out.println("[TRAITS][LOAD] Directory not found: " + TRAITS_DIR.toAbsolutePath());
            return;
        }

        int files = 0;
        int traits = 0;

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(TRAITS_DIR, "*.json")) {
            for (Path p : stream) {
                files++;
                traits += loadFile(p);
            }
        } catch (IOException e) {
            System.out.println("[TRAITS][LOAD][ERROR] " + e.getMessage());
        }

        // ✅ force symétrie + warnings si opposites inconnus
        TraitRegistry.validateOpposites();

        System.out.println("[TRAITS][LOAD] files=" + files + " traits=" + traits);
    }

    private static int loadFile(Path file) {

        try {
            JsonNode root = MAPPER.readTree(Files.readString(file));
            JsonNode arr = root.get("traits");

            if (arr == null || !arr.isArray()) {
                System.out.println("[TRAITS][FILE][SKIP] no 'traits' array: " + file.getFileName());
                return 0;
            }

            int count = 0;

            for (JsonNode t : arr) {

                String id = t.path("id").asText(null);
                if (id == null || id.isBlank()) continue;

                TraitDefinition def = new TraitDefinition(id);
                def.setDescription(t.path("description").asText(id + "_desc"));
                def.setIcon(t.path("icon").asText(""));

                // -------------------------
                // opposites (Option A)
                // -------------------------
                JsonNode opps = t.get("opposites");
                if (opps != null && opps.isArray()) {
                    for (JsonNode n : opps) {
                        if (n != null && n.isTextual()) {
                            def.addOpposite(n.asText());
                        }
                    }
                }

                // -------------------------
                // modifiers (généraux)
                // -------------------------
                JsonNode mods = t.get("modifiers");
                if (mods != null && mods.isObject()) {
                    parseModifierObject(mods, (baseKey, mode, value) ->
                            def.addModifier(baseKey, mode, value)
                    );
                }

                // -------------------------
                // ministry_modifiers
                // -------------------------
                JsonNode mm = t.get("ministry_modifiers");
                if (mm != null && mm.isObject()) {
                    Iterator<Map.Entry<String, JsonNode>> it = mm.fields();
                    while (it.hasNext()) {
                        Map.Entry<String, JsonNode> entry = it.next();
                        String ministryName = entry.getKey();

                        MinistryType type;
                        try {
                            type = MinistryType.valueOf(ministryName);
                        } catch (Exception ex) {
                            System.out.println("[TRAITS][WARN] Unknown MinistryType '" + ministryName + "' in " + file.getFileName());
                            continue;
                        }

                        JsonNode obj = entry.getValue();
                        if (obj != null && obj.isObject()) {
                            parseModifierObject(obj, (baseKey, mode, value) ->
                                    def.addMinistryModifier(type, baseKey, mode, value)
                            );
                        }
                    }
                }

                TraitRegistry.register(def);
                count++;
            }

            System.out.println("[TRAITS][FILE] " + file.getFileName() + " -> " + count);
            return count;

        } catch (Exception e) {
            System.out.println("[TRAITS][FILE][ERROR] " + file.getFileName() + " : " + e.getMessage());
            return 0;
        }
    }

    // =================================================
    // Parsing helpers
    // =================================================

    private interface ModifierConsumer {
        void accept(String baseKey, ModifierKeyMode mode, double value);
    }

    private static void parseModifierObject(JsonNode obj, ModifierConsumer consumer) {

        Iterator<Map.Entry<String, JsonNode>> it = obj.fields();

        while (it.hasNext()) {
            Map.Entry<String, JsonNode> e = it.next();
            String rawKey = e.getKey();
            double rawValue = e.getValue().asDouble(0.0);

            ParsedKey pk = parseKey(rawKey);

            double finalValue = rawValue;

            // Convention HOI4 : mul = pourcentage -> ratio
            if (pk.mode == ModifierKeyMode.MUL) {
                finalValue = rawValue / 100.0;
            }

            consumer.accept(pk.baseKey, pk.mode, finalValue);
        }
    }

    private static final class ParsedKey {
        final String baseKey;
        final ModifierKeyMode mode;

        ParsedKey(String baseKey, ModifierKeyMode mode) {
            this.baseKey = baseKey;
            this.mode = mode;
        }
    }

    private static ParsedKey parseKey(String rawKey) {

        if (rawKey == null) return new ParsedKey("", ModifierKeyMode.ADD);

        if (rawKey.startsWith("add_")) {
            return new ParsedKey(rawKey.substring("add_".length()), ModifierKeyMode.ADD);
        }

        if (rawKey.startsWith("mul_")) {
            return new ParsedKey(rawKey.substring("mul_".length()), ModifierKeyMode.MUL);
        }

        // fallback : key directe = add_key
        return new ParsedKey(rawKey, ModifierKeyMode.ADD);
    }
}
