// file: src/main/java/fr/example/effects/parser/EffectParser.java
package fr.example.effects.parser;

import fr.example.effects.*;
import fr.example.effects.events.TriggerEventEffect;
import fr.example.effects.impl.AddNationalLawEffect;
import fr.example.effects.impl.AddNationalSituationEffect;
import fr.example.effects.impl.RedScreenFilterEffect;
import fr.example.effects.impl.RemoveNationalLawEffect;
import fr.example.effects.impl.RemoveNationalSituationEffect;
import fr.example.effects.laws.SetLawEffect;
import fr.example.effects.laws.UnlockLawEffect;
import fr.example.effects.politics.*;
import fr.example.effects.state.RetrocedeEffect;
import fr.example.effects.state.SetOwnerEffect;
import fr.example.effects.title.AddTitleEffect;
import fr.example.effects.title.ClearTitlesEffect;
import fr.example.effects.title.RemoveTitleEffect;
import fr.example.effects.title.SetTitleEffect;

import java.util.*;

/**
 * EffectParser — COS WM
 *
 * Support:
 * - parse(key, value)            -> effets simples existants
 * - parseMap(map)                -> blocs composés / HOI4-like
 *
 * Support blocs:
 * - if
 * - limit
 * - else_if
 * - else
 *
 * RÈGLES:
 * - trim systématique key/value
 * - stripQuotes sur les valeurs string simples
 * - trigger_event supporté pour NP / décisions / events
 */
public final class EffectParser {

    private EffectParser() {}

    // =================================================
    // PUBLIC API — SIMPLE EFFECTS
    // =================================================

    public static Effect parse(String key, String value) {

        if (key == null || key.isBlank()) {
            return null;
        }

        String k = key.trim();
        String v = (value == null) ? "" : stripQuotes(value);

        switch (k) {

            case "set_president":
                return isBlank(v) ? null : new SetPresidentEffect(v);

            case "set_prime_minister":
                return isBlank(v) ? null : new SetPrimeMinisterEffect(v);

            case "trigger_event":
                return isBlank(v) ? null : new TriggerEventEffect(v);

            case "set_owner":
                return isBlank(v) ? null : new SetOwnerEffect(v);

            case "retrocede":
                return isBlank(v) ? null : new RetrocedeEffect(v);

            case "set_title":
                return isBlank(v) ? null : new SetTitleEffect(v);

            case "add_title":
                return isBlank(v) ? null : new AddTitleEffect(v);

            case "remove_title":
                return isBlank(v) ? null : new RemoveTitleEffect(v);

            case "unlock_law": {
                SlotLaw sl = parseSlotLaw(v);
                if (sl == null) return null;
                return new UnlockLawEffect(sl.slotId, sl.lawId);
            }

            case "set_law": {
                SlotLaw sl = parseSlotLaw(v);
                if (sl == null) return null;
                return new SetLawEffect(sl.slotId, sl.lawId, true);
            }

            case "add_national_situation":
                return isBlank(v) ? null : new AddNationalSituationEffect(v);

            case "remove_national_situation":
                return isBlank(v) ? null : new RemoveNationalSituationEffect(v);

            case "add_national_law":
                return isBlank(v) ? null : new AddNationalLawEffect(v);

            case "remove_national_law":
                return isBlank(v) ? null : new RemoveNationalLawEffect(v);

            case "red_screen_filter":
                return isTrue(v) ? new RedScreenFilterEffect() : null;

            case "clear_titles":
                return isTrue(v) ? new ClearTitlesEffect() : null;
        }

        float numeric;
        try {
            numeric = Float.parseFloat(v);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Invalid numeric value for effect '" + k + "': " + v
            );
        }

        return switch (k) {

            case "set_stability" ->
                    new PoliticalValueEffect(
                            PoliticalValueType.STABILITY,
                            PoliticalOperation.SET,
                            numeric
                    );

            case "add_stability" ->
                    new PoliticalValueEffect(
                            PoliticalValueType.STABILITY,
                            PoliticalOperation.ADD,
                            numeric
                    );

            case "set_war_support" ->
                    new PoliticalValueEffect(
                            PoliticalValueType.WAR_SUPPORT,
                            PoliticalOperation.SET,
                            numeric
                    );

            case "add_war_support" ->
                    new PoliticalValueEffect(
                            PoliticalValueType.WAR_SUPPORT,
                            PoliticalOperation.ADD,
                            numeric
                    );

            case "set_legitimacy" ->
                    new PoliticalValueEffect(
                            PoliticalValueType.LEGITIMACY,
                            PoliticalOperation.SET,
                            numeric
                    );

            case "add_legitimacy" ->
                    new PoliticalValueEffect(
                            PoliticalValueType.LEGITIMACY,
                            PoliticalOperation.ADD,
                            numeric
                    );

            case "set_influence" ->
                    new PoliticalValueEffect(
                            PoliticalValueType.INFLUENCE,
                            PoliticalOperation.SET,
                            numeric
                    );

            case "add_influence" ->
                    new PoliticalValueEffect(
                            PoliticalValueType.INFLUENCE,
                            PoliticalOperation.ADD,
                            numeric
                    );

            case "set_ap" ->
                    new PoliticalValueEffect(
                            PoliticalValueType.ADMIN_POINTS,
                            PoliticalOperation.SET,
                            numeric
                    );

            case "add_ap" ->
                    new PoliticalValueEffect(
                            PoliticalValueType.ADMIN_POINTS,
                            PoliticalOperation.ADD,
                            numeric
                    );

            default -> throw new IllegalArgumentException(
                    "Unknown effect: " + k
            );
        };
    }

    // =================================================
    // PUBLIC API — COMPOSITE / BLOCK EFFECTS
    // =================================================

    /**
     * Parse un bloc d'effets récursif.
     *
     * Exemple:
     * {
     *   "if": {
     *      "limit": { ... },
     *      "add_stability": 10
     *   },
     *   "else": {
     *      "add_stability": -10
     *   }
     * }
     */
    public static Effect parseMap(Map<String, Object> map) {
        if (map == null || map.isEmpty()) {
            return new CompositeEffect();
        }

        if (map.containsKey("if")) {
            return parseIfRoot(map);
        }

        return parseCompositeBlock(map);
    }

    // =================================================
    // IF / ELSE_IF / ELSE
    // =================================================

    @SuppressWarnings("unchecked")
    private static Effect parseIfRoot(Map<String, Object> root) {

        Object ifObj = root.get("if");
        if (!(ifObj instanceof Map<?, ?> ifMapRaw)) {
            throw new IllegalArgumentException("[EFFECT][PARSE] 'if' must be a block/map");
        }

        Map<String, Object> ifMap = castMap(ifMapRaw);

        Map<String, Object> limit = extractLimit(ifMap);
        Effect thenEffect = parseEffectEntriesExcludingKeywords(
                ifMap,
                Set.of("limit")
        );

        List<ElseIfBranch> elseIfs = new ArrayList<>();

        Object elseIfObj = root.get("else_if");
        if (elseIfObj instanceof Map<?, ?> elseIfMapRaw) {
            Map<String, Object> elseIfMap = castMap(elseIfMapRaw);

            Map<String, Object> elifLimit = extractLimit(elseIfMap);
            Effect elifEffect = parseEffectEntriesExcludingKeywords(
                    elseIfMap,
                    Set.of("limit")
            );

            elseIfs.add(new ElseIfBranch(elifLimit, elifEffect));
        } else if (elseIfObj instanceof List<?> list) {
            for (Object o : list) {
                if (!(o instanceof Map<?, ?> m)) continue;

                Map<String, Object> elifMap = castMap(m);
                Map<String, Object> elifLimit = extractLimit(elifMap);
                Effect elifEffect = parseEffectEntriesExcludingKeywords(
                        elifMap,
                        Set.of("limit")
                );

                elseIfs.add(new ElseIfBranch(elifLimit, elifEffect));
            }
        }

        Effect elseEffect = null;
        Object elseObj = root.get("else");
        if (elseObj instanceof Map<?, ?> elseMapRaw) {
            elseEffect = parseCompositeBlock(castMap(elseMapRaw));
        }

        return new IfEffect(limit, thenEffect, elseIfs, elseEffect);
    }

    // =================================================
    // COMPOSITE BLOCK
    // =================================================

    private static Effect parseCompositeBlock(Map<String, Object> map) {

        CompositeEffect out = new CompositeEffect();

        for (Map.Entry<String, Object> e : map.entrySet()) {

            String key = e.getKey();
            Object value = e.getValue();

            if (key == null) continue;

            if ("if".equals(key)) {

                Map<String, Object> wrapper = new LinkedHashMap<>();
                wrapper.put("if", value);

                if (map.containsKey("else_if")) {
                    wrapper.put("else_if", map.get("else_if"));
                }
                if (map.containsKey("else")) {
                    wrapper.put("else", map.get("else"));
                }

                out.add(parseIfRoot(wrapper));
                break;
            }

            if ("else_if".equals(key) || "else".equals(key) || "limit".equals(key)) {
                continue;
            }

            Effect child = parseEntry(key, value);
            if (child != null) {
                out.add(child);
            }
        }

        return out;
    }

    // =================================================
    // ENTRY PARSER
    // =================================================

    private static Effect parseEntry(String key, Object value) {

        if (value == null) {
            return null;
        }

        if (value instanceof Map<?, ?> mapRaw) {

            if ("if".equals(key)) {
                Map<String, Object> wrapper = new LinkedHashMap<>();
                wrapper.put("if", castMap(mapRaw));
                return parseIfRoot(wrapper);
            }

            if ("limit".equals(key)) {
                return null;
            }

            return parseCompositeBlock(castMap(mapRaw));
        }

        if (value instanceof List<?> list) {
            CompositeEffect composite = new CompositeEffect();

            for (Object item : list) {
                if (item instanceof Map<?, ?> m) {
                    composite.add(parseCompositeBlock(castMap(m)));
                } else if (item != null) {
                    Effect fx = parse(key, String.valueOf(item));
                    if (fx != null) composite.add(fx);
                }
            }

            return composite;
        }

        return parse(key, String.valueOf(value));
    }

    // =================================================
    // HELPERS
    // =================================================

    private static Map<String, Object> extractLimit(Map<String, Object> map) {
        if (map == null) return Collections.emptyMap();

        Object obj = map.get("limit");
        if (obj instanceof Map<?, ?> m) {
            return castMap(m);
        }

        return Collections.emptyMap();
    }

    private static Effect parseEffectEntriesExcludingKeywords(
            Map<String, Object> map,
            Set<String> excludedKeys
    ) {
        CompositeEffect composite = new CompositeEffect();
        if (map == null || map.isEmpty()) {
            return composite;
        }

        for (Map.Entry<String, Object> e : map.entrySet()) {
            String key = e.getKey();
            if (key == null) continue;
            if (excludedKeys != null && excludedKeys.contains(key)) continue;

            Effect fx = parseEntry(key, e.getValue());
            if (fx != null) {
                composite.add(fx);
            }
        }

        return composite;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> castMap(Map<?, ?> in) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (in == null) return out;

        for (Map.Entry<?, ?> e : in.entrySet()) {
            out.put(String.valueOf(e.getKey()), e.getValue());
        }
        return out;
    }

    // =================================================
    // Helpers: parse "slot:law" / "slot,law" / "slot.law"
    // =================================================

    private static SlotLaw parseSlotLaw(String raw) {
        if (raw == null) return null;

        String s = raw.trim();
        if (s.isEmpty()) return null;

        s = stripQuotes(s);

        String slotId;
        String lawId;

        if (s.contains(":")) {
            String[] p = s.split(":", 2);
            if (p.length < 2) return null;
            slotId = p[0].trim();
            lawId = p[1].trim();
        } else if (s.contains(",")) {
            String[] p = s.split(",", 2);
            if (p.length < 2) return null;
            slotId = p[0].trim();
            lawId = p[1].trim();
        } else {
            int dot = s.indexOf('.');
            if (dot <= 0 || dot >= s.length() - 1) return null;
            slotId = s.substring(0, dot).trim();
            lawId = s.substring(dot + 1).trim();
        }

        if (slotId.isEmpty() || lawId.isEmpty()) return null;
        return new SlotLaw(slotId, lawId);
    }

    private static boolean isTrue(String value) {
        if (value == null) return false;
        String t = stripQuotes(value).trim();
        return t.equalsIgnoreCase("yes")
                || t.equalsIgnoreCase("true")
                || t.equals("1");
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static String stripQuotes(String s) {
        if (s == null) return null;
        String t = s.trim();
        if (t.length() >= 2) {
            if ((t.startsWith("\"") && t.endsWith("\"")) || (t.startsWith("'") && t.endsWith("'"))) {
                return t.substring(1, t.length() - 1).trim();
            }
        }
        return t;
    }

    private static final class SlotLaw {
        final String slotId;
        final String lawId;

        SlotLaw(String slotId, String lawId) {
            this.slotId = slotId;
            this.lawId = lawId;
        }
    }
}