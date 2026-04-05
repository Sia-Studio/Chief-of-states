// file: src/main/java/fr/example/standardofliving/StandardOfLivingLoader.java
package fr.example.standardofliving;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.util.*;

public final class StandardOfLivingLoader {

    private static final File CLASS_PURCHASE_FILE =
            new File("resources_ldn/standard_of_living/class_purchase.json");

    private static final File CATEGORIES_PRIORITY_FILE =
            new File("resources_ldn/standard_of_living/categories_priority.json");

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private static volatile boolean loaded = false;

    // classId -> rules
    private static final Map<String, List<ClassCategoryRule>> RULES_BY_CLASS = new HashMap<>();

    // categoryId -> resourceIds in priority order
    private static final Map<String, List<String>> RESOURCES_BY_CATEGORY = new HashMap<>();

    private StandardOfLivingLoader() {}

    public static void loadAllIfNeeded() {
        if (loaded) return;
        loadAll();
    }

    public static void loadAll() {
        RULES_BY_CLASS.clear();
        RESOURCES_BY_CATEGORY.clear();

        loadClassPurchase();
        loadCategoriesPriority();

        loaded = true;

        System.out.println("[SOL] loaded classes=" + RULES_BY_CLASS.keySet()
                + " categories=" + RESOURCES_BY_CATEGORY.keySet());

        // logs debug utiles
        if (RULES_BY_CLASS.isEmpty()) {
            System.err.println("[SOL][WARN] RULES_BY_CLASS empty -> class_purchase.json format mismatch?");
        } else {
            String any = RULES_BY_CLASS.keySet().iterator().next();
            System.out.println("[SOL][DBG] sample class=" + any + " rules=" + RULES_BY_CLASS.get(any).size());
        }

        if (RESOURCES_BY_CATEGORY.isEmpty()) {
            System.err.println("[SOL][WARN] RESOURCES_BY_CATEGORY empty -> categories_priority.json format mismatch?");
        } else {
            String any = RESOURCES_BY_CATEGORY.keySet().iterator().next();
            System.out.println("[SOL][DBG] sample category=" + any + " res=" + RESOURCES_BY_CATEGORY.get(any));
        }
    }

    // =========================================================
    // READERS (robustes)
    // =========================================================

    private static void loadClassPurchase() {
        if (!CLASS_PURCHASE_FILE.exists()) {
            System.err.println("[SOL] missing class_purchase.json: " + CLASS_PURCHASE_FILE.getPath());
            return;
        }

        try {
            JsonNode root = MAPPER.readTree(CLASS_PURCHASE_FILE);
            if (root == null || root.isNull()) {
                System.err.println("[SOL] class_purchase.json empty/null");
                return;
            }

            // ✅ support wrapper: { "classes": { lower_class:[...], ... } }
            JsonNode mapNode = root.has("classes") ? root.get("classes") : root;

            if (!mapNode.isObject()) {
                System.err.println("[SOL] class_purchase.json: expected object (or {classes:{...}}), got=" + mapNode.getNodeType());
                return;
            }

            Iterator<Map.Entry<String, JsonNode>> it = mapNode.fields();
            while (it.hasNext()) {
                Map.Entry<String, JsonNode> e = it.next();

                String cls = norm(e.getKey());
                if (cls == null) continue;

                JsonNode arr = e.getValue();
                if (arr == null || !arr.isArray()) {
                    // tolère format bizarre mais log
                    System.err.println("[SOL][WARN] class_purchase: " + cls + " is not array, got=" + (arr == null ? "null" : arr.getNodeType()));
                    continue;
                }

                List<ClassCategoryRule> rules = new ArrayList<>();
                for (JsonNode item : arr) {
                    ClassCategoryRule r = ClassCategoryRule.fromNode(item);
                    if (r != null) rules.add(r);
                }

                rules.sort(Comparator.comparingInt(a -> a.priority));
                RULES_BY_CLASS.put(cls, rules);
            }

        } catch (Exception ex) {
            System.err.println("[SOL] failed to parse class_purchase.json: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private static void loadCategoriesPriority() {
        if (!CATEGORIES_PRIORITY_FILE.exists()) {
            System.err.println("[SOL] missing categories_priority.json: " + CATEGORIES_PRIORITY_FILE.getPath());
            return;
        }

        try {
            JsonNode root = MAPPER.readTree(CATEGORIES_PRIORITY_FILE);
            if (root == null || root.isNull()) {
                System.err.println("[SOL] categories_priority.json empty/null");
                return;
            }

            // ✅ support wrapper: { "categories": { food:[...], ... } }
            JsonNode mapNode = root.has("categories") ? root.get("categories") : root;

            if (!mapNode.isObject()) {
                System.err.println("[SOL] categories_priority.json: expected object (or {categories:{...}}), got=" + mapNode.getNodeType());
                return;
            }

            Iterator<Map.Entry<String, JsonNode>> it = mapNode.fields();
            while (it.hasNext()) {
                Map.Entry<String, JsonNode> e = it.next();

                String cat = norm(e.getKey());
                if (cat == null) continue;

                JsonNode v = e.getValue();
                List<String> out = new ArrayList<>();

                if (v == null || v.isNull()) {
                    RESOURCES_BY_CATEGORY.put(cat, out);
                    continue;
                }

                // ✅ format A: "food": ["wheat","fish",...]
                if (v.isArray()) {
                    for (JsonNode item : v) {
                        String id = asNormText(item);
                        if (id != null) out.add(id);
                    }
                    RESOURCES_BY_CATEGORY.put(cat, out);
                    continue;
                }

                // ✅ format B: "food": { "resources": ["wheat", ...] }
                if (v.isObject()) {
                    JsonNode arr = v.has("resources") ? v.get("resources") : null;
                    if (arr != null && arr.isArray()) {
                        for (JsonNode item : arr) {
                            String id = asNormText(item);
                            if (id != null) out.add(id);
                        }
                    } else {
                        System.err.println("[SOL][WARN] categories_priority: " + cat + " object without resources[]");
                    }
                    RESOURCES_BY_CATEGORY.put(cat, out);
                    continue;
                }

                System.err.println("[SOL][WARN] categories_priority: " + cat + " unsupported nodeType=" + v.getNodeType());
                RESOURCES_BY_CATEGORY.put(cat, out);
            }

        } catch (Exception ex) {
            System.err.println("[SOL] failed to parse categories_priority.json: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private static String asNormText(JsonNode n) {
        if (n == null || n.isNull()) return null;
        if (n.isTextual()) return norm(n.asText());
        // tolère { "id": "wheat" }
        if (n.isObject() && n.has("id")) return norm(n.get("id").asText());
        return norm(String.valueOf(n));
    }

    private static String norm(String s) {
        if (s == null) return null;
        String t = s.trim().toLowerCase(Locale.ROOT);
        return t.isBlank() ? null : t;
    }

    // =========================================================
    // ACCESS
    // =========================================================

    public static List<ClassCategoryRule> getRulesForClass(String classId) {
        loadAllIfNeeded();
        String k = norm(classId);
        if (k == null) return List.of();
        return RULES_BY_CLASS.getOrDefault(k, List.of());
    }

    public static List<String> getResourcePriorityForCategory(String categoryId) {
        loadAllIfNeeded();
        String k = norm(categoryId);
        if (k == null) return List.of();
        return RESOURCES_BY_CATEGORY.getOrDefault(k, List.of());
    }

    public static Set<String> getKnownClasses() {
        loadAllIfNeeded();
        return Set.copyOf(RULES_BY_CLASS.keySet());
    }

    // =========================================================
    // DTO
    // =========================================================
    public static final class ClassCategoryRule {
        public String category;
        public int priority;
        public double budgetShare; // 0..1

        public static ClassCategoryRule fromNode(JsonNode node) {
            if (node == null || node.isNull() || !node.isObject()) return null;

            JsonNode c = node.get("category");
            if (c == null || c.isNull()) return null;
            String cat = c.asText(null);
            cat = (cat == null) ? null : cat.trim();
            if (cat == null || cat.isBlank()) return null;

            int pr = 999;
            JsonNode p = node.get("priority");
            if (p != null && !p.isNull()) {
                if (p.isNumber()) pr = p.asInt(999);
                else {
                    try { pr = Integer.parseInt(p.asText().trim()); } catch (Exception ignored) {}
                }
            }

            // support "budget_share" et "budgetShare"
            double share = 0.0;
            JsonNode b = node.has("budget_share") ? node.get("budget_share") : node.get("budgetShare");
            if (b != null && !b.isNull()) {
                if (b.isNumber()) share = b.asDouble(0.0);
                else {
                    try { share = Double.parseDouble(b.asText().trim()); } catch (Exception ignored) {}
                }
            }

            if (share < 0) share = 0;
            if (share > 1) share = 1;

            ClassCategoryRule r = new ClassCategoryRule();
            r.category = cat.trim().toLowerCase(Locale.ROOT);
            r.priority = pr;
            r.budgetShare = share;
            return r;
        }
    }
}