// file: src/main/java/fr/example/events/parser/EventParser.java
package fr.example.events.parser;

import fr.example.effects.Effect;
import fr.example.effects.parser.EffectParser;
import fr.example.events.Event;
import fr.example.events.EventOption;
import fr.example.events.EventRegistry;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Parser d'events HOI4-like.
 */
public final class EventParser {

    private EventParser() {}

    /**
     * @param id     ID de l'event
     * @param blocks map "bloc" -> contenu clé/valeur
     */
    public static Event parse(
            String id,
            Map<String, Map<String, String>> blocks
    ) {

        Event event = new Event(id);

        // =========================
        // IMMEDIATE
        // =========================
        Map<String, String> immediate = blocks.get("immediate");

        if (immediate != null) {
            for (var e : immediate.entrySet()) {
                Effect effect = EffectParser.parse(
                        e.getKey(),
                        e.getValue()
                );
                event.addImmediateEffect(effect);
            }
        }

        // =========================
        // STATE SCOPES
        // =========================
        for (var entry : blocks.entrySet()) {

            String blockName = entry.getKey();

            if (!blockName.startsWith("state_")) {
                continue;
            }

            String stateId = blockName.substring("state_".length());

            Map<String, String> effects = entry.getValue();

            for (var e : effects.entrySet()) {
                Effect effect = EffectParser.parse(
                        e.getKey(),
                        e.getValue()
                );

                event.addStateEffect(stateId, effect);
            }
        }

        // =========================
        // OPTIONS (plusieurs)
        // =========================
        List<Map.Entry<String, Map<String, String>>> optionEntries = new ArrayList<>();

        for (var entry : blocks.entrySet()) {
            String blockName = entry.getKey();
            if (isOptionBlock(blockName)) {
                optionEntries.add(entry);
            }
        }

        // garde un ordre stable si le loader suffixe les blocs
        optionEntries.sort(Comparator.comparingInt(e -> extractOptionIndex(e.getKey())));

        for (var entry : optionEntries) {
            String blockName = entry.getKey();
            Map<String, String> optionBlock = entry.getValue();

            if (optionBlock == null) continue;

            String optionName = optionBlock.get("name");
            if (optionName == null || optionName.isBlank()) {
                throw new IllegalStateException(
                        "Option without name in event " + id + " block=" + blockName
                );
            }

            EventOption option = new EventOption(optionName);

            for (var e : optionBlock.entrySet()) {
                if ("name".equals(e.getKey())) {
                    continue;
                }

                Effect effect = EffectParser.parse(
                        e.getKey(),
                        e.getValue()
                );

                option.addEffect(effect);
            }

            event.addOption(option);
        }

        // =========================
        // REGISTER (SAFE)
        // =========================
        EventRegistry.register(event);

        return event;
    }

    private static boolean isOptionBlock(String blockName) {
        if (blockName == null || blockName.isBlank()) return false;

        String s = blockName.trim();
        return s.equals("option")
                || s.startsWith("option_")
                || s.startsWith("option#")
                || s.startsWith("option.");
    }

    private static int extractOptionIndex(String blockName) {
        if (blockName == null) return 0;
        if ("option".equals(blockName)) return 0;

        String s = blockName.trim();

        String tail;
        if (s.startsWith("option_")) tail = s.substring("option_".length());
        else if (s.startsWith("option#")) tail = s.substring("option#".length());
        else if (s.startsWith("option.")) tail = s.substring("option.".length());
        else return 0;

        try {
            return Integer.parseInt(tail.trim());
        } catch (Exception ignored) {
            return 0;
        }
    }
}