// file: src/main/java/fr/example/laws/LawLoader.java
package fr.example.laws;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class LawLoader {

    public static LawSlot load(Path path) throws Exception {

        String content = Files.readString(path);

        JSONParser parser = new JSONParser();
        JSONObject root = (JSONObject) parser.parse(content);

        String slotId = (String) root.get("slot");
        LawSlot slot = new LawSlot(slotId);

        if (root.containsKey("default")) {
            slot.setDefaultLawId((String) root.get("default"));
        }

        JSONArray laws = (JSONArray) root.get("laws");

        for (Object obj : laws) {

            JSONObject o = (JSONObject) obj;

            String id = (String) o.get("id");
            String icon = (String) o.get("icon");

            int costLegacy = o.containsKey("cost")
                    ? ((Number) o.get("cost")).intValue()
                    : 0;

            boolean defaultYes =
                    o.containsKey("default")
                            && "yes".equalsIgnoreCase(
                            (String) o.get("default")
                    );

            Map<String, Object> conditions =
                    readObjectMap((JSONObject) o.get("conditions"));

            Map<String, Object> effect =
                    readObjectMap((JSONObject) o.get("effect"));

            Map<String, Object> modifier =
                    readObjectMap((JSONObject) o.get("modifier"));

            if ((modifier == null || modifier.isEmpty()) && o.containsKey("effects")) {
                modifier = readObjectMap((JSONObject) o.get("effects"));
            }

            if (effect == null) effect = new HashMap<>();
            if (modifier == null) modifier = new HashMap<>();

            int daysToEnact = readInt(o, "days_to_enact", 0);

            JSONObject onClick = (JSONObject) o.get("on_click_cost");
            JSONObject onEnact = (JSONObject) o.get("on_enact_cost");

            long clickInfluence = readLong(onClick, "influence_cost", 0L);
            long clickAp = readLong(onClick, "ap_cost", 0L);

            long enactInfluence = readLong(onEnact, "influence_cost", 0L);
            long enactAp = readLong(onEnact, "ap_cost", 0L);

            if (clickInfluence <= 0) clickInfluence = readLong(o, "on_click_influence_cost", 0L);
            if (clickAp <= 0) clickAp = readLong(o, "on_click_ap_cost", 0L);

            if (enactInfluence <= 0) enactInfluence = readLong(o, "on_enact_influence_cost", 0L);
            if (enactAp <= 0) enactAp = readLong(o, "on_enact_ap_cost", 0L);

            slot.addLaw(
                    new Law(
                            id,
                            icon,
                            defaultYes,
                            costLegacy,
                            daysToEnact,
                            clickInfluence,
                            clickAp,
                            enactInfluence,
                            enactAp,
                            conditions,
                            effect,
                            modifier
                    )
            );
        }

        return slot;
    }

    // =================================================
    // RECURSIVE JSON MAP
    // =================================================

    private static Map<String, Object> readObjectMap(JSONObject obj) {

        Map<String, Object> map = new LinkedHashMap<>();
        if (obj == null) return map;

        for (Object keyObj : obj.keySet()) {

            String key = String.valueOf(keyObj);
            Object value = obj.get(key);

            map.put(key, readJsonValue(value));
        }

        return map;
    }

    private static Object readJsonValue(Object value) {

        if (value instanceof JSONObject jo) {
            return readObjectMap(jo);
        }

        if (value instanceof JSONArray ja) {

            List<Object> list = new ArrayList<>();

            for (Object v : ja) {
                list.add(readJsonValue(v));
            }

            return list;
        }

        return value;
    }

    private static int readInt(JSONObject obj, String key, int def) {
        if (obj == null) return def;
        Object v = obj.get(key);
        if (v == null) return def;

        if (v instanceof Number n) return n.intValue();

        try {
            return Integer.parseInt(String.valueOf(v));
        } catch (Exception e) {
            return def;
        }
    }

    private static long readLong(JSONObject obj, String key, long def) {
        if (obj == null) return def;
        Object v = obj.get(key);
        if (v == null) return def;

        if (v instanceof Number n) return n.longValue();

        try {
            return Long.parseLong(String.valueOf(v));
        } catch (Exception e) {
            return def;
        }
    }
}