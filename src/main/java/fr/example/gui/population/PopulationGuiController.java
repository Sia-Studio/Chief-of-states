// file: src/main/java/fr/example/gui/population/PopulationGuiController.java
package fr.example.gui.population;

import fr.example.GameContext;
import fr.example.economy.CountryEconomy;
import fr.example.economy.TaxClass;
import fr.example.game.country.CountryRuntime;
import fr.example.gui.GuiContext;
import fr.example.jobs.JobDefinition;
import fr.example.jobs.JobRegistry;
import fr.example.jobs.SocialClass;
import fr.example.map.State;
import fr.example.population.*;
import fr.example.standardofliving.StandardOfLivingService;

import java.text.NumberFormat;
import java.util.*;

public final class PopulationGuiController {

    private static final int SOL_MAX_ICONS = 6;

    // ✅ ne jamais injecter une icône vide : évite source="" / crash / skip
    private static final String EMPTY_ICON = "textures/resources/unknown_resource.png";

    private PopulationGuiController() {}

    public static void update() {

        // ✅ defaults pour éviter blanks si update early-return
        seedDefaults();

        CountryRuntime country = GameContext.getPlayerCountryOrNull();
        if (country == null || country.getData() == null) return;

        String countryId = country.getData().getId();
        if (countryId == null || countryId.isBlank()) return;

        GuiContext.set("population.country_name", safe(country.getData().getName()));

        // defs
        JobRegistry.loadAll();

        // ✅ FIX lambda: allStates doit être final/effectively final
        final Collection<State> allStates;
        Collection<State> tmpStates;
        try {
            tmpStates = (GameContext.getWorld() != null) ? GameContext.getWorld().getStates() : null;
        } catch (Throwable t) {
            tmpStates = null;
        }
        allStates = tmpStates;

        // même si states null => on garde l’UI (defaults)
        if (allStates == null) {
            System.out.println("[SOL][GUI] allStates=null => keep defaults");
            return;
        }

        long totalPop = 0L, employed = 0L, unemployed = 0L, retired = 0L, disabled = 0L, children = 0L;

        for (State s : allStates) {
            if (s == null || s.isOcean()) continue;
            if (!countryId.equalsIgnoreCase(s.getOwner())) continue;

            totalPop += Math.max(0L, s.getPopulation());

            PopulationBreakdown b = PopulationService.compute(s);
            employed += b.get(PopulationActivity.EMPLOYED);
            unemployed += b.get(PopulationActivity.UNEMPLOYED);
            retired += b.get(PopulationActivity.RETIRED);
            disabled += b.get(PopulationActivity.DISABLED);
            children += b.get(PopulationActivity.CHILDREN);
        }

        float taxRateFallback = readTaxRateSafe();

        // SUMMARY
        GuiContext.set("population.total", fmt(totalPop));
        GuiContext.set("population.employed", fmt(employed));
        GuiContext.set("population.unemployed", fmt(unemployed));
        GuiContext.set("population.retired", fmt(retired));
        GuiContext.set("population.disabled", fmt(disabled));
        GuiContext.set("population.children", fmt(children));
        GuiContext.set("population.tax_rate", Math.round(taxRateFallback * 100f) + "%");

        // JOBS LIST
        GuiContext.clearPrefix("population.jobs.");

        List<JobEmploymentAllocator.JobCounts> counts =
                JobEmploymentAllocator.computeCountryJobs(() -> allStates);

        Map<String, JobEmploymentAllocator.JobCounts> byId = new HashMap<>();
        for (var jc : counts) {
            if (jc != null && jc.jobId != null) byId.put(jc.jobId, jc);
        }

        List<String> jobIds = new ArrayList<>();
        for (JobDefinition d : JobRegistry.all()) {
            if (d != null && d.getId() != null && !d.getId().isBlank()) jobIds.add(d.getId());
        }
        for (String id : byId.keySet()) {
            if (id != null && !id.isBlank() && !jobIds.contains(id)) jobIds.add(id);
        }
        jobIds.sort(String::compareToIgnoreCase);

        int idx = 0;
        for (String jobId : jobIds) {
            if (jobId == null || jobId.isBlank()) continue;

            JobDefinition def = JobRegistry.get(jobId);
            SocialClass sc = (def != null ? def.getSocialClass() : SocialClass.INFERIOR_CLASS);
            int pctSalary = (def != null ? def.getPercentageSalary() : 0);

            float base = 100f;
            float salary = base * (Math.max(0, pctSalary) / 100f);
            float tax = salary * taxRateFallback;

            var jc = byId.get(jobId);
            long slots = (jc != null) ? jc.slots : 0L;
            long filled = (jc != null) ? jc.filled : 0L;

            String p = "population.jobs." + (idx++);
            GuiContext.set(p + ".id", jobId);
            GuiContext.set(p + ".name", jobId);
            GuiContext.set(p + ".count", filled + "/" + slots);
            GuiContext.set(p + ".class", (sc == null ? "INFERIOR_CLASS" : sc.name()));
            GuiContext.set(p + ".salary", Math.round(salary) + " (" + pctSalary + "%)");
            GuiContext.set(p + ".tax", String.valueOf(Math.round(tax)));
        }
        GuiContext.set("population.jobs.count", String.valueOf(idx));

        // SOL (consommation)
        injectSpendRowsFromJobs(country, jobIds, byId, taxRateFallback);
    }

    // =================================================
    // DEFAULTS anti-blank
    // =================================================
    private static void seedDefaults() {
        GuiContext.set("population.country_name", "");
        GuiContext.set("population.total", "0");
        GuiContext.set("population.employed", "0");
        GuiContext.set("population.unemployed", "0");
        GuiContext.set("population.retired", "0");
        GuiContext.set("population.disabled", "0");
        GuiContext.set("population.children", "0");
        GuiContext.set("population.tax_rate", "0%");

        GuiContext.set("population.jobs.count", "0");

        // counts (debug/compat)
        GuiContext.set("population.spend.lower.count", "0");
        GuiContext.set("population.spend.middle.count", "0");
        GuiContext.set("population.spend.upper.count", "0");

        seedSpendPrefix("population.spend.lower");
        seedSpendPrefix("population.spend.middle");
        seedSpendPrefix("population.spend.upper");
    }

    private static void seedSpendPrefix(String prefix) {
        for (int i = 0; i < SOL_MAX_ICONS; i++) {
            String p = prefix + "." + i;

            // ✅ IMPORTANT: jamais vide -> évite rendu qui casse / skip
            GuiContext.set(p + ".icon", EMPTY_ICON);

            GuiContext.set(p + ".tooltip", "");
            GuiContext.set(p + ".percent", "");
            GuiContext.set(p + ".id", "");
        }
    }

    // =================================================
    // SOL
    // =================================================
    private static void injectSpendRowsFromJobs(
            CountryRuntime country,
            List<String> jobIds,
            Map<String, JobEmploymentAllocator.JobCounts> byId,
            float fallbackTaxRate
    ) {
        CountryEconomy eco = safeEconomy(country);

        Map<String, Double> grossByClass = computeGrossByClass(jobIds, byId);
        Map<String, Double> netByClass = computeNetByClass(grossByClass, eco, fallbackTaxRate);

        System.out.println("[SOL][GUI] netByClass=" + netByClass + " grossByClass=" + grossByClass);

        injectSpendRow("lower_class",
                netByClass.getOrDefault("lower_class", 0.0),
                "population.spend.lower",
                SOL_MAX_ICONS);

        injectSpendRow("middle_class",
                netByClass.getOrDefault("middle_class", 0.0),
                "population.spend.middle",
                SOL_MAX_ICONS);

        injectSpendRow("upper_class",
                netByClass.getOrDefault("upper_class", 0.0),
                "population.spend.upper",
                SOL_MAX_ICONS);
    }

    private static CountryEconomy safeEconomy(CountryRuntime c) {
        try { return c != null ? c.getEconomy() : null; }
        catch (Throwable ignored) { return null; }
    }

    private static Map<String, Double> computeGrossByClass(
            List<String> jobIds,
            Map<String, JobEmploymentAllocator.JobCounts> byId
    ) {
        Map<String, Double> gross = new HashMap<>();
        gross.put("lower_class", 0.0);
        gross.put("middle_class", 0.0);
        gross.put("upper_class", 0.0);

        if (jobIds == null || byId == null) return gross;

        for (String jobId : jobIds) {
            JobDefinition def = JobRegistry.get(jobId);
            if (def == null) continue;

            SocialClass sc = def.getSocialClass();
            int pctSalary = def.getPercentageSalary();
            if (pctSalary < 0) pctSalary = 0;

            double salary = 100.0 * (pctSalary / 100.0);

            var jc = byId.get(jobId);
            long filled = (jc != null) ? jc.filled : 0L;
            if (filled <= 0) continue;

            String cls = socialToClassId(sc);
            gross.merge(cls, filled * salary, Double::sum);
        }
        return gross;
    }

    private static Map<String, Double> computeNetByClass(
            Map<String, Double> grossByClass,
            CountryEconomy eco,
            float fallbackTaxRate
    ) {
        Map<String, Double> net = new HashMap<>();
        if (grossByClass == null) return net;

        for (var e : grossByClass.entrySet()) {
            String cls = e.getKey();
            double gross = Math.max(0.0, e.getValue());

            double rate = fallbackTaxRate;
            if (eco != null) {
                TaxClass tc = classIdToTaxClass(cls);
                if (tc != null) {
                    int r = eco.getTaxRate(tc); // 0..100
                    rate = Math.max(0.0, Math.min(1.0, r / 100.0));
                }
            }

            net.put(cls, gross * (1.0 - rate));
        }
        return net;
    }

    private static void injectSpendRow(String classId, double net, String prefix, int maxIcons) {
        // reset row
        seedSpendPrefix(prefix);

        if (net <= 0.0) {
            GuiContext.set(prefix + ".count", "0");
            System.out.println("[SOL][GUI] " + prefix + " net<=0 => keep blanks");
            return;
        }

        Map<String, Double> single = new HashMap<>();
        single.put(classId, net);

        List<StandardOfLivingService.SpendLine> lines =
                StandardOfLivingService.buildSpendLines(single, maxIcons);

        int i = 0;
        for (var l : lines) {
            if (l == null || i >= maxIcons) break;

            String p = prefix + "." + (i++);

            String icon = safe(l.icon);
            if (icon.isBlank()) icon = EMPTY_ICON;

            GuiContext.set(p + ".icon", icon);
            GuiContext.set(p + ".tooltip", safe(l.tooltip));
            GuiContext.set(p + ".percent", safe(l.percent));
            GuiContext.set(p + ".id", safe(l.resourceId));
        }

        GuiContext.set(prefix + ".count", String.valueOf(i));
        System.out.println("[SOL][GUI] " + prefix + " injected=" + i);
    }

    private static String socialToClassId(SocialClass sc) {
        if (sc == null) return "lower_class";
        return switch (sc) {
            case SUPERIOR_CLASS -> "upper_class";
            case MIDDLE_CLASS -> "middle_class";
            default -> "lower_class";
        };
    }

    private static TaxClass classIdToTaxClass(String classId) {
        if (classId == null) return null;
        String k = classId.trim().toLowerCase(Locale.ROOT);
        return switch (k) {
            case "upper_class" -> TaxClass.UPPER;
            case "middle_class" -> TaxClass.MIDDLE;
            case "lower_class" -> TaxClass.LOWER;
            default -> null;
        };
    }

    // =================================================
    // helpers
    // =================================================
    private static float readTaxRateSafe() {
        String[] keys = {"economy.tax_rate", "economy.taxes.rate", "tax.rate", "taxes.rate"};
        for (String k : keys) {
            String v = GuiContext.getResolved(k);
            if (v == null) continue;
            try {
                String t = v.trim().replace("%", "");
                float f = Float.parseFloat(t);
                if (f > 1.5f) f /= 100f;
                if (f < 0f) f = 0f;
                if (f > 1f) f = 1f;
                return f;
            } catch (Exception ignored) {}
        }
        return 0.20f;
    }

    private static String fmt(long v) {
        try {
            String s = NumberFormat.getInstance(Locale.FRANCE).format(v);
            s = s.replace('\u00A0', ' ').replace('\u202F', ' ');
            return s;
        } catch (Exception e) {
            return String.valueOf(v);
        }
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }
}