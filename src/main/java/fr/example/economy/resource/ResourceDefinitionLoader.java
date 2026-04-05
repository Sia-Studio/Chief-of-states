// file: src/main/java/fr/example/economy/resource/ResourceDefinitionLoader.java
package fr.example.economy.resource;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.util.*;

public final class ResourceDefinitionLoader {

    private static final Map<String, ResourceDefinition> DEFINITIONS =
            new HashMap<>();

    private static volatile boolean loaded = false;

    private ResourceDefinitionLoader() {}

    // =================================================
    // PUBLIC API
    // =================================================

    /** ✅ safe: ne recharge qu'une fois (évite reload disque chaque frame) */
    public static void loadAllIfNeeded() {
        if (loaded) return;
        loadAll();
    }

    /** ⚠️ force reload (dev/debug) */
    public static void forceReload() {
        loaded = false;
        loadAll();
    }

    public static void loadAll() {

        DEFINITIONS.clear();
        loaded = true;

        File file = new File("resources_ldn/resources/resources.json");

        if (!file.exists()) {
            System.err.println("[RES] ⚠️ resources.json introuvable: " + file.getPath());
            return;
        }

        ObjectMapper mapper = new ObjectMapper()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        try {
            ResourceDefinitionsFile defs =
                    mapper.readValue(file, ResourceDefinitionsFile.class);

            if (defs == null || defs.getResources() == null) {
                System.out.println("[RES] ⚠️ resources.json vide");
                return;
            }

            int added = 0;

            for (ResourceDefinition def : defs.getResources()) {
                if (def == null) continue;

                String id = norm(def.getId());
                if (id == null) continue;

                DEFINITIONS.put(id, def);
                added++;
            }

            System.out.println("[RES] ✅ Ressources chargées: " + added
                    + " ids=" + DEFINITIONS.keySet());

        } catch (Exception e) {
            System.err.println("[RES] ❌ Erreur chargement resources.json: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static Map<String, ResourceDefinition> getAll() {
        return Collections.unmodifiableMap(DEFINITIONS);
    }

    public static ResourceDefinition get(String id) {
        String k = norm(id);
        if (k == null) return null;
        return DEFINITIONS.get(k);
    }

    // =================================================
    // HELPERS
    // =================================================
    private static String norm(String s) {
        if (s == null) return null;
        String t = s.trim().toLowerCase(Locale.ROOT);
        return t.isBlank() ? null : t;
    }
}