package fr.example.gui.nationalprojects;

import fr.example.GameContext;
import fr.example.effects.Effect;
import fr.example.effects.EffectContext;
import fr.example.effects.EffectExecutor;
import fr.example.effects.parser.EffectParser;
import fr.example.game.World;
import fr.example.game.country.CountryRuntime;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;

public final class NationalProjectsEffectBridge {

    private NationalProjectsEffectBridge() {}

    public static void executeSelectedProjectEffects(CountryRuntime country, Object projectDef) {
        executeBlock("selected_project", country, projectDef);
    }

    public static void executeCompleteProjectEffects(CountryRuntime country, Object projectDef) {
        executeBlock("complete_project", country, projectDef);
    }

    private static void executeBlock(String blockName, CountryRuntime country, Object def) {
        if (country == null || def == null || blockName == null) return;

        String pid = readStringField(def, "id");
        if (pid == null || pid.isBlank()) pid = "unknown";

        Object rawBlock = findBlockObject(def, blockName);

        System.out.println("[NPROJECTS][EFFECTS] " + blockName
                + " rawBlockType=" + ((rawBlock == null) ? "null" : rawBlock.getClass().getName())
                + " id=" + pid);

        List<Effect> effects = parseEffectsFromBlock(rawBlock);

        if (effects.isEmpty()) {
            System.out.println("[NPROJECTS][EFFECTS] " + blockName + ": no effects (id=" + pid + ")");
            return;
        }

        World world = getWorldOrNull();
        if (world == null) {
            System.err.println("[NPROJECTS][EFFECTS] " + blockName + ": world is null -> cannot execute (id=" + pid + ")");
            return;
        }

        EffectContext ctx = new EffectContext(world, country, null);

        System.out.println("[NPROJECTS][EFFECTS] " + blockName
                + ": executing " + effects.size()
                + " effect(s) (id=" + pid + ")");

        try {
            EffectExecutor.execute(effects, ctx);
            System.out.println("[NPROJECTS][EFFECTS] " + blockName + ": execute done (id=" + pid + ")");
        } catch (Throwable t) {
            System.err.println("[NPROJECTS][EFFECTS] " + blockName + ": execute FAILED (id=" + pid + ") : " + t);
            t.printStackTrace();
        }
    }

    private static Object findBlockObject(Object def, String blockName) {
        Object o = readField(def, blockName);
        if (o != null) return o;

        String camel = toCamel(blockName);
        o = readField(def, camel);
        if (o != null) return o;

        if ("selected_project".equals(blockName)) {
            o = readField(def, "selectedEffects");
            if (o != null) return o;
            o = readField(def, "selectedProjectEffects");
            if (o != null) return o;
        } else if ("complete_project".equals(blockName)) {
            o = readField(def, "completeEffects");
            if (o != null) return o;
            o = readField(def, "completeProjectEffects");
            if (o != null) return o;
        }

        Object blocks = readField(def, "blocks");
        if (blocks instanceof Map<?,?> map) {
            Object v = map.get(blockName);
            if (v != null) return v;
            v = map.get(camel);
            if (v != null) return v;
        }

        return null;
    }

    private static String toCamel(String snake) {
        if (snake == null) return "";
        String[] parts = snake.split("_");
        if (parts.length == 0) return "";
        StringBuilder sb = new StringBuilder(parts[0]);
        for (int i = 1; i < parts.length; i++) {
            String p = parts[i];
            if (p == null || p.isEmpty()) continue;
            sb.append(Character.toUpperCase(p.charAt(0)));
            if (p.length() > 1) sb.append(p.substring(1));
        }
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private static List<Effect> parseEffectsFromBlock(Object rawBlock) {

        if (rawBlock == null) return Collections.emptyList();

        if (rawBlock instanceof List<?> list && !list.isEmpty() && list.get(0) instanceof Effect) {
            List<Effect> out = new ArrayList<>();
            for (Object it : list) if (it instanceof Effect e) out.add(e);
            return out;
        }

        if (rawBlock instanceof Map<?,?> map) {
            return parseFromMap(map);
        }

        if (rawBlock instanceof List<?> list) {
            return parseFromLines(list);
        }

        if (rawBlock instanceof String s) {
            return parseFromRawString(s);
        }

        Object entries = readField(rawBlock, "entries");
        if (entries instanceof Map<?,?> m2) return parseFromMap(m2);

        Object values = readField(rawBlock, "values");
        if (values instanceof Map<?,?> m3) return parseFromMap(m3);

        return Collections.emptyList();
    }

    private static List<Effect> parseFromMap(Map<?,?> map) {
        if (map == null || map.isEmpty()) return Collections.emptyList();

        List<Effect> out = new ArrayList<>();
        for (Map.Entry<?,?> e : map.entrySet()) {
            if (e == null) continue;

            String key = (e.getKey() == null) ? null : String.valueOf(e.getKey()).trim();
            if (key == null || key.isEmpty()) continue;

            Object rv = e.getValue();
            String val = stringifyValue(rv);

            if (rv instanceof Map<?,?>) continue;
            if (rv instanceof List<?>) {
                List<?> l = (List<?>) rv;
                if (l.size() == 1) val = stringifyValue(l.get(0));
                else continue;
            }

            System.out.println("[NPROJECTS][EFFECTS][PARSE] key=" + key + " value=" + val);

            Effect eff = safeParseEffect(key, val);
            if (eff != null) {
                out.add(eff);
            }
        }
        return out;
    }

    private static List<Effect> parseFromLines(List<?> list) {
        if (list == null || list.isEmpty()) return Collections.emptyList();

        List<Effect> out = new ArrayList<>();
        for (Object it : list) {
            if (it == null) continue;
            String line = String.valueOf(it).trim();
            if (line.isEmpty()) continue;
            if (line.equals("{") || line.equals("}")) continue;

            int eq = line.indexOf('=');
            if (eq <= 0) continue;

            String key = line.substring(0, eq).trim();
            String val = stripQuotes(line.substring(eq + 1).trim());

            System.out.println("[NPROJECTS][EFFECTS][PARSE] key=" + key + " value=" + val);

            Effect eff = safeParseEffect(key, val);
            if (eff != null) out.add(eff);
        }
        return out;
    }

    private static List<Effect> parseFromRawString(String raw) {
        if (raw == null || raw.isBlank()) return Collections.emptyList();
        String[] lines = raw.split("\n");
        List<Object> l = new ArrayList<>();
        Collections.addAll(l, lines);
        return parseFromLines(l);
    }

    private static Effect safeParseEffect(String key, String val) {
        try {
            Effect fx = EffectParser.parse(key, val);
            System.out.println("[NPROJECTS][EFFECTS][PARSE_OK] key=" + key
                    + " value=" + val
                    + " effect=" + (fx == null ? "null" : fx.getClass().getSimpleName()));
            return fx;
        } catch (Throwable t) {
            System.err.println("[NPROJECTS][EFFECTS][PARSE_ERROR] key=" + key + " value=" + val + " -> " + t);
            t.printStackTrace();
            return null;
        }
    }

    private static String stringifyValue(Object v) {
        if (v == null) return "";
        String s = String.valueOf(v).trim();
        return stripQuotes(s);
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

    private static World getWorldOrNull() {
        try {
            return GameContext.getWorldOrNull();
        } catch (Throwable ignored) {}

        try {
            World w = GameContext.getWorld();
            if (w != null) return w;
        } catch (Throwable ignored) {}

        try {
            Method m = GameContext.class.getMethod("getWorld");
            Object o = m.invoke(null);
            if (o instanceof World w) return w;
        } catch (Throwable ignored) {}

        return null;
    }

    private static Object readField(Object obj, String name) {
        if (obj == null || name == null || name.isBlank()) return null;
        try {
            Field f = obj.getClass().getField(name);
            return f.get(obj);
        } catch (Throwable ignored) {}
        try {
            Field f = obj.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return f.get(obj);
        } catch (Throwable ignored) {}
        return null;
    }

    private static String readStringField(Object obj, String name) {
        Object o = readField(obj, name);
        if (o == null) return null;
        String s = String.valueOf(o).trim();
        return s.isEmpty() ? null : s;
    }
}