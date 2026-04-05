// file: src/main/java/fr/example/events/loader/EventLoader.java
package fr.example.events.loader;

import fr.example.events.parser.EventParser;
import fr.example.parser.BlockFileParser;

import java.nio.file.*;
import java.util.*;

/**
 * Loader d'events.
 *
 * ✅ FIX IMPORTANT (COS WM):
 * BlockFileParser nomme les blocs imbriqués en LIFO (child_event),
 * donc un event HOI4-like :
 *
 * event = {
 *   id = test_event
 *   immediate = { ... }
 *   option = { ... }
 * }
 *
 * produit des clés :
 * - event
 * - immediate_event
 * - option_event
 * - state_1451_event
 *
 * Or EventParser attend:
 * - immediate
 * - option
 * - state_1451
 *
 * => normalizeEventBlocks() remap *_event -> * (SAFE, spécifique aux events)
 */
public final class EventLoader {

    private static final Path ROOT =
            Paths.get("resources_ldn", "events");

    private EventLoader() {}

    public static void loadAll() {

        if (!Files.exists(ROOT)) {
            System.err.println(
                    "[EVENTS] Directory not found: " + ROOT
            );
            return;
        }

        try (DirectoryStream<Path> ds =
                     Files.newDirectoryStream(
                             ROOT,
                             path -> {
                                 String name =
                                         path.getFileName()
                                                 .toString();
                                 return name.endsWith(".event")
                                         || name.endsWith(".txt");
                             }
                     )) {

            int count = 0;

            for (Path file : ds) {

                // =========================
                // PARSE BLOCS (Dedda / Medda)
                // =========================
                Map<String, Map<String, String>> blocks =
                        BlockFileParser.parse(file);

                // ✅ FIX : support event={ immediate={...} option={...} }
                blocks = normalizeEventBlocks(blocks);

                Map<String, String> eventBlock =
                        blocks.get("event");

                if (eventBlock == null) {
                    System.err.println(
                            "[EVENTS] Missing 'event' block in "
                                    + file.getFileName()
                    );
                    continue;
                }

                String id = eventBlock.get("id");

                if (id == null || id.isBlank()) {
                    throw new IllegalStateException(
                            "Event without id in " + file
                    );
                }

                // =========================
                // PARSE MÉTIER
                // =========================
                EventParser.parse(id, blocks);
                count++;
            }

            System.out.println(
                    "[EVENTS] Loaded " + count + " events"
            );

        } catch (Exception e) {
            throw new RuntimeException(
                    "Failed loading events", e
            );
        }
    }

    // =================================================
    // ✅ NORMALIZE EVENT BLOCKS
    // =================================================
    private static Map<String, Map<String, String>> normalizeEventBlocks(
            Map<String, Map<String, String>> in
    ) {
        if (in == null || in.isEmpty()) return in;

        // On ne fait ce remap que si le fichier ressemble bien à un event imbriqué
        // (sinon on ne touche rien).
        if (!in.containsKey("event")) return in;

        boolean hasChildEventKey = false;
        for (String k : in.keySet()) {
            if (k != null && k.endsWith("_event")) {
                hasChildEventKey = true;
                break;
            }
        }
        if (!hasChildEventKey) return in;

        Map<String, Map<String, String>> out = new LinkedHashMap<>(in);

        // Remap: immediate_event -> immediate, option_event -> option, state_1451_event -> state_1451
        List<String> keys = new ArrayList<>(out.keySet());

        for (String k : keys) {
            if (k == null) continue;

            if (k.endsWith("_event")) {
                String newKey = k.substring(0, k.length() - "_event".length());

                // ne pas écraser si déjà présent
                if (!out.containsKey(newKey)) {
                    out.put(newKey, out.get(k));
                }
            }
        }

        return out;
    }
}
