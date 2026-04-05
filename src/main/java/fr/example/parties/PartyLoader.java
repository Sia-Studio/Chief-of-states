package fr.example.parties;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Loader des partis politiques.
 *
 * RÈGLES :
 * - resources_ldn/parties/*.json
 * - chaque fichier peut contenir :
 *   - un OBJET (1 parti)
 *   - un TABLEAU (N partis)
 *   - un OBJET { "parties": [ ... ] }
 *
 * 🔒 La légalité est gérée par Country / PartyContext
 */
public final class PartyLoader {

    private static final Path ROOT =
            Paths.get("resources_ldn", "parties");

    private static final ObjectMapper MAPPER =
            new ObjectMapper();

    private PartyLoader() {}

    // =================================================
    // API INTERNE
    // =================================================
    private static List<Party> loadAllInternal() {

        List<Party> collected = new ArrayList<>();

        try (var stream = Files.walk(ROOT)) {

            stream
                    .filter(p -> p.toString().endsWith(".json"))
                    .forEach(p -> loadFile(p, collected));

        } catch (Exception e) {
            throw new RuntimeException(
                    "❌ Failed to load parties", e
            );
        }

        return collected;
    }

    // =================================================
    // API PRINCIPALE (SIDE-EFFECT)
    // =================================================
    public static void loadAll() {

        List<Party> parties = loadAllInternal();
        PartyRegistry.registerAll(parties);

        System.out.println(
                "[PARTY] Total loaded parties = " + parties.size()
        );
    }

    // =================================================
    // API LEGACY (RETOUR LISTE)
    // =================================================
    public static List<Party> loadAllParties() {

        List<Party> parties = loadAllInternal();
        PartyRegistry.registerAll(parties);
        return parties;
    }

    // =================================================
    // LOAD FILE
    // =================================================
    private static void loadFile(
            Path file,
            List<Party> out
    ) {
        try (Reader reader = Files.newBufferedReader(file)) {

            JsonNode root = MAPPER.readTree(reader);
            if (root == null) return;

            // =========================
            // CAS 1 : { "parties": [ ... ] }
            // =========================
            if (root.isObject() && root.has("parties")) {

                JsonNode arr = root.get("parties");
                if (arr.isArray()) {
                    for (JsonNode node : arr) {
                        if (node.isObject()) {
                            loadSingle(node, file, out);
                        }
                    }
                }
                return;
            }

            // =========================
            // CAS 2 : { ... } = 1 parti
            // =========================
            if (root.isObject()) {
                loadSingle(root, file, out);
            }

            // =========================
            // CAS 3 : [ ... ] = N partis
            // =========================
            else if (root.isArray()) {
                for (JsonNode node : root) {
                    if (node.isObject()) {
                        loadSingle(node, file, out);
                    }
                }
            }

        } catch (Exception e) {
            throw new RuntimeException(
                    "❌ Error loading parties file: " + file, e
            );
        }
    }

    // =================================================
    // LOAD ONE PARTY
    // =================================================
    private static void loadSingle(
            JsonNode node,
            Path source,
            List<Party> out
    ) {
        try {
            Party party = MAPPER.treeToValue(node, Party.class);

            if (party == null
                    || party.getId() == null
                    || party.getId().isBlank()) {

                System.err.println(
                        "[PARTY] Skipped party without id in "
                                + source.getFileName()
                );
                return;
            }

            out.add(party);

            System.out.println(
                    "[PARTY] Parsed party "
                            + party.getId()
                            + " from " + source.getFileName()
            );

        } catch (Exception e) {
            throw new RuntimeException(
                    "❌ Failed to parse party in " + source, e
            );
        }
    }
}
