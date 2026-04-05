// file: src/main/java/fr/example/translations/TranslationManager.java
package fr.example.translations;

import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * TranslationManager — COS WM
 *
 * Dossier:
 *   resources_ldn/translations/<language>/*.yml
 *
 * Support HOI4-like:
 * - Fichiers peuvent contenir un root "l_english:" / "l_french:" ...
 *   -> on "skip" ce root et on flatten directement les clés.
 *
 * Convention :
 * - "$key" => traduction forcée de key
 * - "key"  => traduction AUTO si la clé existe (sinon inchangé)
 *
 * Compat:
 * - "&key" => traduction forcée de key (HOI4-style, pour GUI/tooltip)
 * - "Lulu &Lalala" => remplace les &keys dans le texte (récursif)
 *
 * ✅ PATCH STARTUP PARALLEL SAFE :
 * - build local puis publication atomique
 * - lock reload
 */
public final class TranslationManager {

    private static final Path ROOT =
            Paths.get("resources_ldn", "translations");

    private static volatile String currentLanguage = "english";
    private static volatile String defaultLanguage = "english";

    private static volatile Map<String, String> current = Collections.emptyMap();
    private static volatile Map<String, String> fallback = Collections.emptyMap();

    private static volatile boolean initialized = false;
    private static final Object RELOAD_LOCK = new Object();

    private static final int MAX_AMP_DEPTH = 12;

    private static final Pattern AMP_KEY =
            Pattern.compile("&([A-Za-z0-9_.\\-]+)");

    private TranslationManager() {}

    // =================================================
    // INIT / CONFIG
    // =================================================
    public static void init() {
        if (initialized) return;
        synchronized (RELOAD_LOCK) {
            if (initialized) return;
            initialized = true;
            reloadAll();
        }
    }

    public static void setDefaultLanguage(String lang) {
        if (lang == null || lang.isBlank()) return;
        synchronized (RELOAD_LOCK) {
            defaultLanguage = normalize(lang);
            reloadAll();
        }
    }

    public static void setLanguage(String lang) {
        if (lang == null || lang.isBlank()) return;
        synchronized (RELOAD_LOCK) {
            currentLanguage = normalize(lang);
            reloadAll();
        }
    }

    public static String getLanguage() {
        return currentLanguage;
    }

    public static Set<String> listAvailableLanguages() {
        if (!Files.isDirectory(ROOT)) return Set.of();
        try (var s = Files.list(ROOT)) {
            Set<String> out = new TreeSet<>();
            s.filter(Files::isDirectory)
                    .forEach(p -> out.add(p.getFileName().toString()));
            return out;
        } catch (Exception e) {
            return Set.of();
        }
    }

    // =================================================
    // RELOAD
    // =================================================
    public static void reloadAll() {
        synchronized (RELOAD_LOCK) {
            Map<String, String> newFallback = new HashMap<>();
            Map<String, String> newCurrent = new HashMap<>();

            loadLanguageInto(defaultLanguage, newFallback);
            loadLanguageInto(currentLanguage, newCurrent);

            fallback = Collections.unmodifiableMap(newFallback);
            current = Collections.unmodifiableMap(newCurrent);

            System.out.println("[TR] default=" + defaultLanguage
                    + " current=" + currentLanguage
                    + " keys(current)=" + current.size()
                    + " keys(default)=" + fallback.size());
        }
    }

    private static void loadLanguageInto(String lang, Map<String, String> out) {

        Path dir = ROOT.resolve(lang);
        if (!Files.isDirectory(dir)) {
            System.err.println("[TR] Missing language dir: " + dir);
            return;
        }

        List<Path> files = new ArrayList<>();
        try (var s = Files.walk(dir)) {
            s.filter(Files::isRegularFile)
                    .filter(p -> {
                        String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
                        return n.endsWith(".yml") || n.endsWith(".yaml");
                    })
                    .forEach(files::add);
        } catch (Exception e) {
            System.err.println("[TR] Failed to walk " + dir + " : " + e.getMessage());
            return;
        }

        files.sort(Comparator.comparing(Path::toString));

        Yaml yaml = new Yaml();

        for (Path f : files) {
            try (InputStream in = Files.newInputStream(f)) {

                Object root = yaml.load(in);
                if (root == null) continue;

                if (root instanceof Map<?, ?> map) {
                    Map<?, ?> effective = unwrapHoi4Root(map);
                    flatten("", effective, out);
                } else {
                    System.out.println("[TR] Skip non-map yaml: " + f);
                }

            } catch (Exception e) {
                System.err.println("[TR] Failed to parse " + f + " : " + e.getMessage());
            }
        }
    }

    private static Map<?, ?> unwrapHoi4Root(Map<?, ?> map) {
        if (map == null || map.isEmpty()) return map;

        if (map.size() == 1) {
            Object onlyKey = map.keySet().iterator().next();
            if (onlyKey != null) {
                String k = String.valueOf(onlyKey).trim();
                if (k.startsWith("l_")) {
                    Object v = map.get(onlyKey);
                    if (v instanceof Map<?, ?> inner) {
                        return inner;
                    }
                }
            }
        }

        for (var e : map.entrySet()) {
            Object kObj = e.getKey();
            if (kObj == null) continue;
            String k = String.valueOf(kObj).trim();
            if (!k.startsWith("l_")) continue;
            Object v = e.getValue();
            if (v instanceof Map<?, ?> inner) {
                return inner;
            }
        }

        return map;
    }

    private static void flatten(String prefix, Map<?, ?> map, Map<String, String> out) {

        for (var entry : map.entrySet()) {

            Object kObj = entry.getKey();
            if (kObj == null) continue;

            String part = String.valueOf(kObj).trim();
            if (part.isEmpty()) continue;

            String key = prefix.isEmpty() ? part : (prefix + "." + part);
            Object v = entry.getValue();

            if (v instanceof Map<?, ?> child) {
                flatten(key, child, out);
                continue;
            }

            if (v instanceof List<?> list) {
                out.put(key, joinList(list));
                continue;
            }

            if (v == null) continue;

            out.put(key, String.valueOf(v));
        }
    }

    private static String joinList(List<?> list) {
        StringBuilder sb = new StringBuilder();
        for (Object o : list) {
            if (o == null) continue;
            if (sb.length() > 0) sb.append("\n");
            sb.append(String.valueOf(o));
        }
        return sb.toString();
    }

    private static String normalize(String lang) {
        return lang.trim().toLowerCase(Locale.ROOT);
    }

    // =================================================
    // API TRADUCTION
    // =================================================
    public static String tr(String key) {
        if (key == null) return "";
        String k = key.trim();
        if (k.isEmpty()) return "";

        Map<String, String> cur = current;
        Map<String, String> fb = fallback;

        String v = cur.get(k);
        if (v != null) return v;

        v = fb.get(k);
        if (v != null) return v;

        return k;
    }

    public static String trIfKey(String s) {
        if (s == null) return null;
        String t = s.trim();
        if (t.startsWith("$") && t.length() > 1) {
            return tr(t.substring(1).trim());
        }
        return s;
    }

    public static boolean hasKey(String key) {
        if (key == null) return false;
        String k = key.trim();
        if (k.isEmpty()) return false;

        Map<String, String> cur = current;
        Map<String, String> fb = fallback;

        return cur.containsKey(k) || fb.containsKey(k);
    }

    public static String trAuto(String s) {
        if (s == null) return null;

        String t = s.trim();
        if (t.isEmpty()) return s;

        if (t.startsWith("$") && t.length() > 1) {
            String base = tr(t.substring(1).trim());
            return resolveAmpInText(base);
        }

        if (t.startsWith("&") && t.length() > 1) {
            String base = tr(t.substring(1).trim());
            return resolveAmpInText(base);
        }

        if (hasKey(t)) {
            String base = tr(t);
            return resolveAmpInText(base);
        }

        return resolveAmpInText(s);
    }

    public static String trAmp(String keyOrAmp) {
        if (keyOrAmp == null) return null;
        String t = keyOrAmp.trim();
        if (t.isEmpty()) return keyOrAmp;

        String key = t.startsWith("&") ? t.substring(1).trim() : t;

        if (!hasKey(key)) return keyOrAmp;

        String base = tr(key);
        return resolveAmpInText(base);
    }

    public static String resolveAmpInText(String text) {
        if (text == null) return null;
        if (text.indexOf('&') < 0) return text;

        return expandAmp(text, new HashSet<>(), 0);
    }

    private static String expandAmp(String text, Set<String> visited, int depth) {
        if (text == null) return null;
        if (depth > MAX_AMP_DEPTH) return text;
        if (text.indexOf('&') < 0) return text;

        Matcher m = AMP_KEY.matcher(text);
        StringBuffer sb = new StringBuffer();

        boolean changed = false;

        while (m.find()) {
            String key = m.group(1);

            if (visited.contains(key)) {
                m.appendReplacement(sb, Matcher.quoteReplacement("&" + key));
                continue;
            }

            if (!hasKey(key)) {
                m.appendReplacement(sb, Matcher.quoteReplacement("&" + key));
                continue;
            }

            changed = true;

            visited.add(key);
            String base = tr(key);
            String expanded = expandAmp(base, visited, depth + 1);
            visited.remove(key);

            m.appendReplacement(sb, Matcher.quoteReplacement(expanded));
        }

        m.appendTail(sb);

        String out = sb.toString();

        if (changed && out.indexOf('&') >= 0) {
            return expandAmp(out, visited, depth + 1);
        }

        return out;
    }
}