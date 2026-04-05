// file: src/main/java/fr/example/standardofliving/StandardOfLivingService.java
package fr.example.standardofliving;

import fr.example.economy.resource.ResourceDefinition;
import fr.example.economy.resource.ResourceDefinitionLoader;

import java.util.*;

public final class StandardOfLivingService {

    private StandardOfLivingService() {}

    public static final class SpendLine {
        public String resourceId;
        public String icon;
        public String tooltip;   // "&wheat" par défaut
        public String percent;   // "12%"
        public double share;     // 0..1 (utile pour tri)
    }

    /**
     * @param netByClass map("lower_class"/"middle_class"/"upper_class" -> net money)
     * @return lignes triées desc (top)
     */
    public static List<SpendLine> buildSpendLines(Map<String, Double> netByClass, int maxLines) {

        StandardOfLivingLoader.loadAllIfNeeded();
        ResourceDefinitionLoader.loadAllIfNeeded(); // ✅ FIX (pas de reload disque)

        if (netByClass == null || netByClass.isEmpty()) return List.of();

        double totalNet = 0.0;
        for (double v : netByClass.values()) totalNet += Math.max(0.0, v);
        if (totalNet <= 0.0) return List.of();

        // resourceId -> share of total net
        Map<String, Double> shareByRes = new HashMap<>();

        for (var e : netByClass.entrySet()) {
            String cls = norm(e.getKey());
            double net = Math.max(0.0, e.getValue());
            if (cls == null || net <= 0) continue;

            var rules = StandardOfLivingLoader.getRulesForClass(cls);
            if (rules.isEmpty()) continue;

            // normalise budget_share si somme > 1
            double sum = 0.0;
            for (var r : rules) sum += Math.max(0.0, r.budgetShare);
            double normFactor = (sum > 1.0) ? (1.0 / sum) : 1.0;

            for (var r : rules) {
                String cat = norm(r.category);
                if (cat == null) continue;

                double shareCat = Math.max(0.0, r.budgetShare) * normFactor;
                if (shareCat <= 0) continue;

                // resource prioritaire de la catégorie (MVP)
                List<String> resList = StandardOfLivingLoader.getResourcePriorityForCategory(cat);
                if (resList.isEmpty()) continue;

                String resId = norm(resList.get(0));
                if (resId == null) continue;

                double shareTotal = (net * shareCat) / totalNet; // part du budget global
                shareByRes.merge(resId, shareTotal, Double::sum);
            }
        }

        if (shareByRes.isEmpty()) return List.of();

        List<SpendLine> out = new ArrayList<>();
        for (var e : shareByRes.entrySet()) {
            String resId = e.getKey();
            double share = Math.max(0.0, e.getValue());
            if (resId == null || resId.isBlank() || share <= 0) continue;

            ResourceDefinition def = ResourceDefinitionLoader.get(resId);
            if (def == null) continue;

            SpendLine line = new SpendLine();
            line.resourceId = resId;
            line.icon = def.getIcon();
            line.tooltip = "&" + resId;
            line.share = share;
            line.percent = Math.round(share * 100.0) + "%";
            out.add(line);
        }

        out.sort((a, b) -> Double.compare(b.share, a.share));
        if (maxLines > 0 && out.size() > maxLines) out = out.subList(0, maxLines);

        return out;
    }

    private static String norm(String s) {
        if (s == null) return null;
        String t = s.trim().toLowerCase(Locale.ROOT);
        return t.isBlank() ? null : t;
    }
}