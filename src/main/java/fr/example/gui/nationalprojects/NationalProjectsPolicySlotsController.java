// file: src/main/java/fr/example/gui/nationalprojects/NationalProjectsPolicySlotsController.java
package fr.example.gui.nationalprojects;

import fr.example.game.country.CountryRuntime;
import fr.example.gui.GuiContext;

import java.util.*;

/**
 * NationalProjectsPolicySlotsController — COS WM
 *
 * Objectif:
 * - Dans policy.gui: 1 slot par catégorie (catégories custom possibles)
 * - Un slot apparait si:
 *   - la catégorie a au moins 1 projet AVAILABLE (visible+available+!completed)
 *   - OU la catégorie a un projet ACTIVE (active+!completed)
 *
 * Injection:
 * - np.categories.count
 * - np.categories.<i>.id
 * - np.categories.<i>.title
 * - np.categories.<i>.icon
 * - np.categories.<i>.project_id
 * - np.categories.<i>.project_name
 * - np.categories.<i>.project_time
 * - np.categories.<i>.action   (np.open_category.<cat>)
 */
public final class NationalProjectsPolicySlotsController {

    private NationalProjectsPolicySlotsController() {}

    public static void updateForCountry(CountryRuntime c) {

        if (c == null || c.getData() == null) {
            clear();
            System.out.println("[NPROJECTS][POLICY] updateForCountry: country=null -> clear");
            return;
        }

        String countryId = c.getData().getId();

        // Build dataset (utilise ton service existant)
        NationalProjectsTreeDataset ds = NationalProjectsService.buildDatasetForCountry(c);
        if (ds == null) {
            clear();
            System.out.println("[NPROJECTS][POLICY] dataset=null -> clear");
            return;
        }

        // Group nodes by category
        Map<String, List<NationalProjectsTreeDataset.Node>> byCat = new LinkedHashMap<>();
        for (var n : ds.nodes) {
            if (n == null) continue;
            if (n.id == null || n.id.isBlank()) continue;
            if (!n.visible) continue;

            String cat = (n.category == null || n.category.isBlank()) ? "default" : n.category.trim();
            byCat.computeIfAbsent(cat, k -> new ArrayList<>()).add(n);
        }

        // For each category, decide if it should appear, and pick a "representative" project:
        // - prefer ACTIVE
        // - else prefer AVAILABLE
        // - else none => category hidden
        List<CategorySlot> slots = new ArrayList<>();

        for (var e : byCat.entrySet()) {
            String cat = e.getKey();
            List<NationalProjectsTreeDataset.Node> nodes = e.getValue();

            NationalProjectsTreeDataset.Node pick = pickRepresentative(nodes);
            if (pick == null) continue; // => hide category

            CategorySlot s = new CategorySlot();
            s.categoryId = cat;
            s.projectId = pick.id;
            s.projectName = safe(pick.name, pick.id);

            // icon: si le node n’a rien, fallback global
            s.icon = (pick.icon == null || pick.icon.isBlank())
                    ? "textures/national_projects/unknown_national_project.png"
                    : pick.icon.trim();

            // time text
            if (pick.completed) s.time = "✔";
            else if (pick.active) {
                s.time = Math.max(0, pick.remainingDays) + "/" + Math.max(0, pick.totalDays);
            } else {
                // dispo mais pas actif
                s.time = (pick.totalDays > 0) ? ("0/" + pick.totalDays) : "";
            }

            // action to open the big screen on that category
            s.action = "np.open_category." + cat;

            slots.add(s);
        }

        // sort deterministic (categoryId)
        slots.sort(Comparator.comparing(a -> a.categoryId));

        // Inject count
        GuiContext.set("np.categories.count", String.valueOf(slots.size()));

        // Inject each slot
        for (int i = 0; i < slots.size(); i++) {
            CategorySlot s = slots.get(i);

            String pfx = "np.categories." + i + ".";
            GuiContext.set(pfx + "id", s.categoryId);
            GuiContext.set(pfx + "title", titleForCategory(s.categoryId));
            GuiContext.set(pfx + "icon", s.icon);

            GuiContext.set(pfx + "project_id", s.projectId);
            GuiContext.set(pfx + "project_name", s.projectName);
            GuiContext.set(pfx + "project_time", s.time);

            GuiContext.set(pfx + "action", s.action);

            System.out.println("[NPROJECTS][POLICY][SLOT] i=" + i
                    + " cat=" + s.categoryId
                    + " project=" + s.projectId
                    + " icon=" + s.icon
                    + " action=" + s.action);
        }

        System.out.println("[NPROJECTS][POLICY] update OK country=" + countryId
                + " categoriesShown=" + slots.size()
                + " totalNodes=" + ds.nodes.size());
    }

    private static NationalProjectsTreeDataset.Node pickRepresentative(List<NationalProjectsTreeDataset.Node> nodes) {
        if (nodes == null || nodes.isEmpty()) return null;

        NationalProjectsTreeDataset.Node bestActive = null;
        NationalProjectsTreeDataset.Node bestAvail = null;

        for (var n : nodes) {
            if (n == null) continue;
            if (n.completed) continue;

            if (n.active) {
                bestActive = n;
                break; // active wins
            }

            boolean okAvail = n.available && !n.locked;
            if (okAvail && bestAvail == null) bestAvail = n;
        }

        return (bestActive != null) ? bestActive : bestAvail;
    }

    private static void clear() {
        GuiContext.set("np.categories.count", "0");
    }

    private static String safe(String s, String fallback) {
        if (s == null) return fallback;
        String t = s.trim();
        return t.isEmpty() ? fallback : t;
    }

    private static String titleForCategory(String catId) {
        // tu peux brancher une localisation "&np_category_<id>" si tu veux plus tard
        if (catId == null || catId.isBlank()) return "Catégorie";
        return catId;
    }

    private static final class CategorySlot {
        String categoryId;
        String projectId;
        String projectName;
        String icon;
        String time;
        String action;
    }
}