// file: src/main/java/fr/example/gui/nationalprojects/NationalProjectsRuntimeService.java
package fr.example.gui.nationalprojects;

import java.util.*;

/**
 * NationalProjectsRuntimeService — COS WM
 *
 * ✅ MULTI-CATEGORIES :
 * - un pays peut avoir plusieurs projets actifs en parallèle
 * - MAIS jamais 2 projets actifs dans la même catégorie
 */
public final class NationalProjectsRuntimeService {

    // countryId -> (category -> ActiveProject)
    private static final Map<String, Map<String, ActiveProject>> ACTIVE =
            new HashMap<>();

    private NationalProjectsRuntimeService() {}

    public static ActiveProject getActive(String countryId, String category) {
        if (countryId == null || countryId.isBlank()) return null;
        String cid = countryId.trim();

        Map<String, ActiveProject> byCat = ACTIVE.get(cid);
        if (byCat == null || byCat.isEmpty()) return null;

        String cat = safeCat(category);
        return byCat.get(cat);
    }

    /** Compat : retourne le 1er actif (si tu as encore des anciens affichages policy.np.*). */
    public static ActiveProject getAnyActive(String countryId) {
        if (countryId == null || countryId.isBlank()) return null;
        Map<String, ActiveProject> byCat = ACTIVE.get(countryId.trim());
        if (byCat == null || byCat.isEmpty()) return null;
        for (ActiveProject ap : byCat.values()) {
            if (ap != null) return ap;
        }
        return null;
    }

    public static boolean hasActiveInCategory(String countryId, String category) {
        return getActive(countryId, category) != null;
    }

    public static boolean start(String countryId, NationalProjectsLoader.ProjectDef def) {
        if (countryId == null || countryId.isBlank()) return false;
        if (def == null || def.id == null || def.id.isBlank()) return false;

        String cid = countryId.trim();
        String cat = safeCat(def.category);

        Map<String, ActiveProject> byCat = ACTIVE.computeIfAbsent(cid, k -> new HashMap<>());

        // règle: jamais 2 projets de la même catégorie en parallèle
        if (byCat.containsKey(cat)) {
            System.out.println("[NPROJECTS][RUNTIME][START][DENY] country=" + cid
                    + " category=" + cat + " alreadyActive=" + byCat.get(cat).id);
            return false;
        }

        int total = Math.max(1, def.timeForCompletionDays);

        ActiveProject ap = new ActiveProject();
        ap.id = def.id.trim();
        ap.icon = def.icon == null ? "" : def.icon.trim();
        ap.name = ap.id;
        ap.category = cat;

        ap.totalDays = total;
        ap.remainingDays = total;

        ap.active = true;
        ap.completed = false;
        ap.progress = 0f;

        byCat.put(cat, ap);

        System.out.println("[NPROJECTS][RUNTIME][START][OK] country=" + cid
                + " category=" + cat + " id=" + ap.id + " totalDays=" + ap.totalDays);

        return true;
    }

    /** À appeler 1 fois/jour par pays. */
    public static void tickDay(String countryId) {
        if (countryId == null || countryId.isBlank()) return;
        String cid = countryId.trim();

        Map<String, ActiveProject> byCat = ACTIVE.get(cid);
        if (byCat == null || byCat.isEmpty()) return;

        for (ActiveProject ap : new ArrayList<>(byCat.values())) {
            if (ap == null) continue;

            ap.remainingDays = Math.max(0, ap.remainingDays - 1);

            if (ap.remainingDays <= 0) {
                ap.completed = true;
                ap.active = false;
                ap.progress = 1f;

                System.out.println("[NPROJECTS][RUNTIME][DONE] country=" + cid
                        + " category=" + ap.category + " id=" + ap.id);

                // option: garder en mémoire en “completed”, ou remove
                // byCat.remove(ap.category);
            } else {
                ap.active = true;
                ap.completed = false;
                ap.progress = 1f - (ap.remainingDays / (float) Math.max(1, ap.totalDays));
            }
        }
    }

    /** Pour le policy : liste des catégories actives + leurs projets. */
    public static Map<String, ActiveProject> getAllActiveByCategory(String countryId) {
        if (countryId == null || countryId.isBlank()) return Map.of();
        Map<String, ActiveProject> byCat = ACTIVE.get(countryId.trim());
        if (byCat == null || byCat.isEmpty()) return Map.of();
        return Map.copyOf(byCat);
    }

    private static String safeCat(String category) {
        if (category == null) return "";
        String c = category.trim();
        return c.isEmpty() ? "" : c;
    }

    public static final class ActiveProject {
        public String id;
        public String name;
        public String icon;
        public String category;

        public int totalDays;
        public int remainingDays;

        public boolean active = true;
        public boolean completed = false;

        public float progress = 0f; // 0..1
    }
}