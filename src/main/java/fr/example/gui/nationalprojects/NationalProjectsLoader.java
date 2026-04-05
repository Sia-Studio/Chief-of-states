// file: src/main/java/fr/example/gui/nationalprojects/NationalProjectsLoader.java
package fr.example.gui.nationalprojects;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * NationalProjectsLoader — COS WM (STABLE)
 *
 * ✅ Support:
 * - grid_x / grid_y
 * - grill_x / grill_y (typos tolérées)
 * - x / y (legacy)
 * - coordonnées décimales supportées (float)
 *
 * ✅ default = yes/no (au niveau fichier)
 * Règle :
 * - si un pays a ses propres projets (allowed Country = XXX),
 *   alors on NE charge PAS les projets "__ALL__" issus des fichiers default = yes
 *
 * ✅ HOOKS:
 * - selected_project { ... }  -> ProjectDef.selected_project (Map<String,String>)
 * - complete_project { ... }  -> ProjectDef.complete_project (Map<String,String>)
 *
 * ✅ REQUIRES (AND/OR):
 * - requires = { A B } => A ET B (groupes unitaires)
 * - requires = { OR = { A B } } => (A OU B)
 * - mix: requires = { OR={A B} C } => (A OU B) ET C
 *
 * ✅ RELATIVE POSITION:
 * - relative_position = SOME_ID
 * - grid_x/grid_y deviennent relatifs à SOME_ID (comme HOI4)
 */
public final class NationalProjectsLoader {

    private static final Path ROOT = Paths.get("resources_ldn", "national_projects");

    private static final Map<String, List<ProjectDef>> BY_COUNTRY = new LinkedHashMap<>();
    private static final Map<String, Boolean> FILE_DEFAULT_YES_BY_KEY = new LinkedHashMap<>();
    private static volatile boolean loaded = false;

    private NationalProjectsLoader() {}

    // =========================================================
    // PUBLIC API
    // =========================================================

    public static void loadAllIfNeeded() {
        if (loaded) return;
        synchronized (NationalProjectsLoader.class) {
            if (loaded) return;
            loadAll();
            loaded = true;
        }
    }

    public static List<ProjectDef> getForCountry(String countryId) {
        loadAllIfNeeded();
        if (countryId == null || countryId.isBlank()) return Collections.emptyList();

        String cid = countryId.trim();
        boolean hasSpecific = BY_COUNTRY.containsKey(cid);

        List<ProjectDef> out = new ArrayList<>();

        if (!hasSpecific) {
            List<ProjectDef> generic = BY_COUNTRY.get("__ALL__");
            if (generic != null && !generic.isEmpty()) {
                Boolean defYes = FILE_DEFAULT_YES_BY_KEY.get("__ALL__");
                if (Boolean.TRUE.equals(defYes)) out.addAll(generic);
            }
        }

        List<ProjectDef> specific = BY_COUNTRY.get(cid);
        if (specific != null && !specific.isEmpty()) out.addAll(specific);

        return out;
    }

    public static void forceReload() {
        synchronized (NationalProjectsLoader.class) {
            loaded = false;
            BY_COUNTRY.clear();
            FILE_DEFAULT_YES_BY_KEY.clear();
            loadAll();
            loaded = true;
        }
    }

    // =========================================================
    // LOAD
    // =========================================================

    private static void loadAll() {

        BY_COUNTRY.clear();
        FILE_DEFAULT_YES_BY_KEY.clear();

        if (!Files.exists(ROOT)) {
            System.err.println("[NPROJECTS][LOAD] Missing folder: " + ROOT.toAbsolutePath());
            return;
        }

        try (DirectoryStream<Path> ds = Files.newDirectoryStream(ROOT, "*.txt")) {

            int files = 0;

            for (Path p : ds) {
                if (p == null) continue;

                String raw = Files.readString(p, StandardCharsets.UTF_8);
                ParsedFile parsed = parseFile(raw);

                files++;

                System.out.println("[NPROJECTS][FILE] " + p.getFileName()
                        + " key=" + parsed.key
                        + " allowed=" + parsed.allowedCountry
                        + " defaultYes=" + parsed.defaultYes
                        + " projects=" + parsed.defs.size()
                );

                String key = parsed.key;
                if (key == null || key.isBlank()) key = "__ALL__";
                key = key.trim();

                FILE_DEFAULT_YES_BY_KEY.put(key, parsed.defaultYes);

                if (!parsed.defs.isEmpty()) {
                    BY_COUNTRY.computeIfAbsent(key, k -> new ArrayList<>()).addAll(parsed.defs);
                }
            }

            System.out.println("[NPROJECTS][LOAD] files=" + files + " loaded countries=" + BY_COUNTRY.size());
            System.out.println("[NPROJECTS][DBG] ROOT=" + ROOT.toAbsolutePath());
            System.out.println("[NPROJECTS][DBG] KEYS=" + BY_COUNTRY.keySet());

        } catch (IOException e) {
            System.err.println("[NPROJECTS][LOAD] Error reading folder: " + ROOT.toAbsolutePath());
            e.printStackTrace();
        }
    }

    // =========================================================
    // PARSER
    // =========================================================

    private static ParsedFile parseFile(String raw) {

        ParsedFile pf = new ParsedFile();

        if (raw == null) {
            pf.key = "__ALL__";
            pf.defaultYes = true;
            return pf;
        }

        List<String> toks = tokenize(raw);

        int i = 0;
        while (i < toks.size()) {

            String t = toks.get(i);

            if ("national_project".equals(t)) {
                i = skipEquals(toks, i + 1);

                if (i < toks.size() && "{".equals(toks.get(i))) {
                    int[] out = parseNationalProjectBlock(toks, i, pf);
                    i = out[0];
                    continue;
                }
            }

            i++;
        }

        if (pf.allowedCountry != null && !pf.allowedCountry.isBlank()) {
            pf.key = pf.allowedCountry.trim();
        } else {
            pf.key = "__ALL__";
        }

        return pf;
    }

    private static int[] parseNationalProjectBlock(List<String> toks, int openBraceIndex, ParsedFile pf) {

        int i = openBraceIndex + 1;

        while (i < toks.size()) {

            String k = toks.get(i);

            if ("}".equals(k)) {
                return new int[]{ i + 1 };
            }

            if ("allowed".equals(k)) {
                i = skipEquals(toks, i + 1);
                if (i < toks.size() && "{".equals(toks.get(i))) {
                    Map<String, String> m = parseSimpleKVBlock(toks, i);
                    String ctry = m.get("Country");
                    if (ctry != null && !ctry.isBlank()) pf.allowedCountry = ctry.trim();
                    i = skipBlock(toks, i);
                    continue;
                }
            }

            if ("default".equals(k)) {
                i = skipEquals(toks, i + 1);
                if (i < toks.size()) {
                    pf.defaultYes = isYes(toks.get(i));
                    i++;
                    continue;
                }
            }

            // projectId = { ... }
            if (isIdentifier(k)) {
                String possibleEq = (i + 1 < toks.size()) ? toks.get(i + 1) : null;
                if ("=".equals(possibleEq)) {
                    int j = i + 2;
                    if (j < toks.size() && "{".equals(toks.get(j))) {
                        ProjectDef def = parseProjectDef(k, toks, j);
                        if (def != null) pf.defs.add(def);
                        i = skipBlock(toks, j);
                        continue;
                    }
                }
            }

            i++;
        }

        return new int[]{ toks.size() };
    }

    private static ProjectDef parseProjectDef(String id, List<String> toks, int openBraceIndex) {

        ProjectDef d = new ProjectDef();
        d.id = (id == null) ? null : id.trim();

        int i = openBraceIndex + 1;

        while (i < toks.size()) {

            String k = toks.get(i);

            if ("}".equals(k)) {
                return d;
            }

            if (isIdentifier(k)) {
                i = skipEquals(toks, i + 1);
                if (i >= toks.size()) break;

                if ("{".equals(toks.get(i))) {

                    if ("requires".equals(k)) {
                        d.requiresGroups.clear();
                        d.requiresGroups.addAll(parseRequiresBlock(toks, i));
                        d.requiresFlat.clear();
                        for (List<String> g : d.requiresGroups) d.requiresFlat.addAll(g);
                        i = skipBlock(toks, i);
                        continue;
                    }

                    if ("opposite".equals(k) || "opposites".equals(k) || "oppositeIds".equals(k)) {
                        List<String> list = parseStringListBlock(toks, i);
                        d.opposite.addAll(list);
                        i = skipBlock(toks, i);
                        continue;
                    }

                    if ("selected_project".equals(k)) {
                        d.selected_project.clear();
                        d.selected_project.putAll(parseHookBlock(toks, i));
                        i = skipBlock(toks, i);
                        continue;
                    }

                    if ("complete_project".equals(k)) {
                        d.complete_project.clear();
                        d.complete_project.putAll(parseHookBlock(toks, i));
                        i = skipBlock(toks, i);
                        continue;
                    }

                    i = skipBlock(toks, i);
                    continue;
                }

                String v = toks.get(i);

                switch (k) {
                    case "icon" -> d.icon = stripQuotes(v);
                    case "category" -> d.category = stripQuotes(v);
                    case "time_for_completion" -> d.timeForCompletionDays = parseIntSafe(v, 0);
                    case "grid_x", "grill_x", "x" -> d.gridX = parseFloatSafe(v, d.gridX);
                    case "grid_y", "grill_y", "y" -> d.gridY = parseFloatSafe(v, d.gridY);
                    case "relative_position" -> d.relative_position = stripQuotes(v);
                    case "oppositeId" -> d.oppositeId = stripQuotes(v);
                    default -> {}
                }

                i++;
                continue;
            }

            i++;
        }

        return d;
    }

    // =========================================================
    // REQUIRES PARSER (AND + OR)
    // =========================================================

    /**
     * Retourne une liste de groupes.
     * Chaque groupe = alternatives (OR) -> au moins 1 doit être complété.
     * Tous les groupes doivent être satisfaits (AND).
     */
    private static List<List<String>> parseRequiresBlock(List<String> toks, int openBraceIndex) {

        List<List<String>> groups = new ArrayList<>();
        int i = openBraceIndex + 1;

        while (i < toks.size()) {

            String t = toks.get(i);

            if ("}".equals(t)) break;

            if ("OR".equalsIgnoreCase(t)) {
                i = skipEquals(toks, i + 1);
                if (i < toks.size() && "{".equals(toks.get(i))) {
                    List<String> alts = parseStringListBlock(toks, i);
                    alts.removeIf(s -> s == null || s.isBlank());
                    if (!alts.isEmpty()) groups.add(new ArrayList<>(alts));
                    i = skipBlock(toks, i);
                    continue;
                }
                i++;
                continue;
            }

            if ("AND".equalsIgnoreCase(t)) {
                i++;
                continue;
            }

            if (isIdentifier(t)) {
                String id = stripQuotes(t).trim();
                if (!id.isEmpty()) groups.add(List.of(id));
                i++;
                continue;
            }

            if ("{".equals(t)) {
                i = skipBlock(toks, i);
                continue;
            }

            i++;
        }

        return groups;
    }

    // =========================================================
    // HOOK PARSER
    // =========================================================

    private static Map<String, String> parseHookBlock(List<String> toks, int openBraceIndex) {
        Map<String, String> out = new LinkedHashMap<>();
        int i = openBraceIndex + 1;

        while (i < toks.size()) {
            String k = toks.get(i);

            if ("}".equals(k)) return out;

            if (isIdentifier(k)) {
                i = skipEquals(toks, i + 1);
                if (i >= toks.size()) break;

                if ("{".equals(toks.get(i))) {
                    i = skipBlock(toks, i);
                    continue;
                }

                out.put(k, stripQuotes(toks.get(i)));
                i++;
                continue;
            }

            i++;
        }
        return out;
    }

    // =========================================================
    // LOW-LEVEL UTIL
    // =========================================================

    private static List<String> tokenize(String raw) {
        List<String> out = new ArrayList<>();
        if (raw == null) return out;

        int n = raw.length();
        StringBuilder cur = new StringBuilder();
        boolean inString = false;
        char stringQuote = 0;

        for (int i = 0; i < n; i++) {
            char c = raw.charAt(i);

            if (!inString && c == '#') {
                flushToken(out, cur);
                while (i < n && raw.charAt(i) != '\n') i++;
                continue;
            }

            if (inString) {
                cur.append(c);
                if (c == stringQuote) {
                    inString = false;
                    flushToken(out, cur);
                }
                continue;
            }

            if (c == '"' || c == '\'') {
                flushToken(out, cur);
                inString = true;
                stringQuote = c;
                cur.append(c);
                continue;
            }

            if (Character.isWhitespace(c)) {
                flushToken(out, cur);
                continue;
            }

            if (c == '{' || c == '}' || c == '=') {
                flushToken(out, cur);
                out.add(String.valueOf(c));
                continue;
            }

            cur.append(c);
        }

        flushToken(out, cur);
        return out;
    }

    private static void flushToken(List<String> out, StringBuilder cur) {
        if (cur.length() == 0) return;
        String t = cur.toString().trim();
        cur.setLength(0);
        if (!t.isEmpty()) out.add(t);
    }

    private static int skipEquals(List<String> toks, int i) {
        if (i < toks.size() && "=".equals(toks.get(i))) return i + 1;
        return i;
    }

    private static int skipBlock(List<String> toks, int openBraceIndex) {
        int depth = 0;
        for (int i = openBraceIndex; i < toks.size(); i++) {
            String t = toks.get(i);
            if ("{".equals(t)) depth++;
            else if ("}".equals(t)) {
                depth--;
                if (depth == 0) return i + 1;
            }
        }
        return toks.size();
    }

    private static Map<String, String> parseSimpleKVBlock(List<String> toks, int openBraceIndex) {
        Map<String, String> out = new LinkedHashMap<>();
        int i = openBraceIndex + 1;

        while (i < toks.size()) {
            String k = toks.get(i);
            if ("}".equals(k)) return out;

            if (isIdentifier(k)) {
                i = skipEquals(toks, i + 1);
                if (i >= toks.size()) break;

                if ("{".equals(toks.get(i))) {
                    i = skipBlock(toks, i);
                    continue;
                }

                out.put(k, stripQuotes(toks.get(i)));
                i++;
                continue;
            }

            i++;
        }
        return out;
    }

    private static List<String> parseStringListBlock(List<String> toks, int openBraceIndex) {
        List<String> out = new ArrayList<>();
        int i = openBraceIndex + 1;

        while (i < toks.size()) {
            String t = toks.get(i);
            if ("}".equals(t)) return out;

            if (!"{".equals(t) && !"=".equals(t)) {
                String s = stripQuotes(t);
                if (s != null && !s.isBlank()) out.add(s.trim());
            }

            i++;
        }

        return out;
    }

    private static boolean isIdentifier(String s) {
        if (s == null || s.isBlank()) return false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isLetterOrDigit(c) || c == '_' || c == '.' || c == '-') continue;
            return false;
        }
        return true;
    }

    private static boolean isYes(String v) {
        if (v == null) return false;
        String t = stripQuotes(v).trim();
        return t.equalsIgnoreCase("yes") || t.equalsIgnoreCase("true") || t.equals("1");
    }

    private static int parseIntSafe(String v, int def) {
        if (v == null) return def;
        try {
            return Integer.parseInt(stripQuotes(v).trim());
        } catch (Exception e) {
            return def;
        }
    }

    private static float parseFloatSafe(String v, float def) {
        if (v == null) return def;
        try {
            return Float.parseFloat(stripQuotes(v).trim().replace(',', '.'));
        } catch (Exception e) {
            return def;
        }
    }

    private static String stripQuotes(String v) {
        if (v == null) return "";
        String t = v.trim();
        if (t.length() >= 2) {
            if ((t.startsWith("\"") && t.endsWith("\"")) || (t.startsWith("'") && t.endsWith("'"))) {
                return t.substring(1, t.length() - 1).trim();
            }
        }
        return t;
    }

    // =========================================================
    // INTERNAL TYPES
    // =========================================================

    private static final class ParsedFile {
        String key = "__ALL__";
        String allowedCountry = "";
        boolean defaultYes = true;
        final List<ProjectDef> defs = new ArrayList<>();
    }

    public static final class ProjectDef {
        public String id;

        public String icon;
        public String category;

        public int timeForCompletionDays;

        public float gridX;
        public float gridY;

        public String relative_position;

        public String oppositeId;
        public final List<String> opposite = new ArrayList<>();

        // AND de groupes OR
        public final List<List<String>> requiresGroups = new ArrayList<>();

        // compat debug
        public final List<String> requiresFlat = new ArrayList<>();

        // hooks
        public final Map<String, String> selected_project = new LinkedHashMap<>();
        public final Map<String, String> complete_project = new LinkedHashMap<>();
    }
}