// file: src/main/java/fr/example/gui/nationalprojects/NationalProjectsPolicyController.java
package fr.example.gui.nationalprojects;

import fr.example.GameContext;
import fr.example.game.country.CountryRuntime;
import fr.example.gui.GuiContext;

import java.util.*;

public final class NationalProjectsPolicyController {

    private NationalProjectsPolicyController() {}

    public static void updateForPlayerCountry() {
        CountryRuntime c = GameContext.getPlayerCountryOrNull();
        if (c == null) {
            GuiContext.set("policy.np_categories.count", "0");
            return;
        }

        NationalProjectsTreeDataset ds = NationalProjectsService.buildDatasetForCountry(c);
        if (ds == null || ds.nodes == null || ds.nodes.isEmpty()) {
            GuiContext.set("policy.np_categories.count", "0");
            return;
        }

        // cat -> list nodes
        Map<String, List<NationalProjectsTreeDataset.Node>> byCat = new LinkedHashMap<>();
        for (var n : ds.nodes) {
            if (n == null || !n.visible) continue;
            String cat = (n.category == null || n.category.isBlank()) ? "default" : n.category.trim();
            byCat.computeIfAbsent(cat, k -> new ArrayList<>()).add(n);
        }

        // build slots (only cats that have active OR available nodes)
        List<String> cats = new ArrayList<>(byCat.keySet());
        cats.sort(String::compareTo);

        int idx = 0;

        for (String cat : cats) {

            List<NationalProjectsTreeDataset.Node> nodes = byCat.get(cat);
            if (nodes == null || nodes.isEmpty()) continue;

            NationalProjectsTreeDataset.Node active = null;
            int availableCount = 0;

            for (var n : nodes) {
                if (n == null) continue;
                if (n.active) active = n;
                if (n.available && !n.active && !n.completed && !n.locked) availableCount++;
            }

            // ✅ règle : si un projet est actif dans la catégorie,
            // alors "prochains lançables" = 0 (tu ne veux pas proposer)
            if (active != null) {
                availableCount = 0;
            }

            boolean shouldShow = (active != null) || (availableCount > 0);
            if (!shouldShow) continue;

            String prefix = "policy.np_categories." + idx + ".";

            // icon / name / time / available_count / action_open
            if (active != null) {

                GuiContext.set(prefix + "icon", safe(active.icon, "textures/national_projects/unknown_national_project.png"));
                GuiContext.set(prefix + "name", safe(active.name, "&" + active.id)); // traduction auto côté render
                GuiContext.set(prefix + "time", "En cours");
                GuiContext.set(prefix + "available_count", String.valueOf(availableCount));

            } else {
                // slot “catégorie” (pas de projet actif)
                // icon : prend le premier node icône (ou unknown)
                String icon = "textures/national_projects/unknown_national_project.png";
                for (var n : nodes) {
                    if (n != null && n.icon != null && !n.icon.isBlank()) { icon = n.icon.trim(); break; }
                }

                GuiContext.set(prefix + "icon", icon);
                GuiContext.set(prefix + "name", "&np_category_" + cat); // optionnel si tu as une clé yml
                GuiContext.set(prefix + "time", "");
                GuiContext.set(prefix + "available_count", String.valueOf(availableCount));
            }

            // ✅ action: ouvre l'écran NP (toujours tous les projets)
            GuiContext.set(prefix + "action_open", "open.national_projects");

            idx++;
        }

        GuiContext.set("policy.np_categories.count", String.valueOf(idx));
    }

    private static String safe(String s, String def) {
        if (s == null) return def;
        String t = s.trim();
        return t.isEmpty() ? def : t;
    }
}