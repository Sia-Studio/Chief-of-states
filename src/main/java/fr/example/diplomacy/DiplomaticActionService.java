// file: src/main/java/fr/example/diplomacy/DiplomaticActionService.java
package fr.example.diplomacy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.example.gui.GuiContext;

import java.io.File;
import java.util.*;

/**
 * ✅ PATCH STARTUP PARALLEL SAFE :
 * - build local puis publication atomique
 * - plus d'injection GuiContext dans loadAll()
 * - injection GUI déplacée dans injectGuiLabels()
 */
public final class DiplomaticActionService {

    private static final ObjectMapper mapper = new ObjectMapper();

    private static volatile Map<String, DiplomaticAction> actions =
            Collections.emptyMap();

    private DiplomaticActionService() {}

    public static void loadAll() {

        File folder = new File("resources_ldn/diplomatic_actions");
        if (!folder.exists()) {
            actions = Collections.emptyMap();
            return;
        }

        File[] files = folder.listFiles((d, n) -> n.endsWith(".json"));
        if (files == null || files.length == 0) {
            actions = Collections.emptyMap();
            return;
        }

        Arrays.sort(files, Comparator.comparing(File::getName));

        Map<String, DiplomaticAction> local = new LinkedHashMap<>();

        for (File f : files) {
            try {
                JsonNode root = mapper.readTree(f);

                DiplomaticAction action = new DiplomaticAction(
                        root.path("id").asText(),
                        root.path("label").asText(),
                        root.path("requires_relation").asText(),
                        root.path("opinion_min").asInt()
                );

                if (action.getId() == null || action.getId().isBlank()) {
                    System.err.println("⚠ Action diplomatique invalide (id vide) : " + f.getName());
                    continue;
                }

                local.put(action.getId(), action);

            } catch (Exception e) {
                System.err.println("⚠ Action diplomatique invalide : " + f.getName());
            }
        }

        actions = Collections.unmodifiableMap(local);
        System.out.println("[DIPLO] Loaded diplomatic actions=" + actions.size());
    }

    /**
     * Injection GUI séparée du loader.
     * À appeler sur le thread principal après le boot si nécessaire.
     */
    public static void injectGuiLabels() {
        Map<String, DiplomaticAction> snapshot = actions;
        for (DiplomaticAction action : snapshot.values()) {
            if (action == null) continue;
            if (action.getId() == null || action.getId().isBlank()) continue;
            GuiContext.set(action.getId(), action.getLabel());
        }
    }

    public static DiplomaticAction get(String id) {
        return actions.get(id);
    }

    public static Collection<DiplomaticAction> getAll() {
        return actions.values();
    }
}