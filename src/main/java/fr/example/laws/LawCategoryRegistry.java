package fr.example.laws;

import java.util.*;

public final class LawCategoryRegistry {

    private static final Map<String, List<String>> CATEGORIES =
            new LinkedHashMap<>(); // ⚠️ IMPORTANT

    private LawCategoryRegistry() {}

    public static void register(Map<String, List<String>> categories) {

        CATEGORIES.clear();

        if (categories != null) {
            CATEGORIES.putAll(categories);
        }

        System.out.println("[LAWS][CATEGORIES] ===============================");
        System.out.println(
                "[LAWS][CATEGORIES] count = " + CATEGORIES.size()
        );

        for (Map.Entry<String, List<String>> e : CATEGORIES.entrySet()) {
            System.out.println(
                    "[LAWS][CATEGORIES] category=" + e.getKey()
                            + " slots=" + e.getValue()
            );
        }
        System.out.println("[LAWS][CATEGORIES] ===============================");
    }

    public static Map<String, List<String>> getAll() {
        return Collections.unmodifiableMap(CATEGORIES);
    }

    public static List<String> getSlots(String categoryId) {
        return CATEGORIES.get(categoryId);
    }
}
