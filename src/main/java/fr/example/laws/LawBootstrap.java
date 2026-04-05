// file: src/main/java/fr/example/laws/LawBootstrap.java
package fr.example.laws;

import fr.example.conditions.ConditionContext;
import fr.example.conditions.context.ConditionEvaluator;
import fr.example.conditions.context.PartyContext;

import java.util.List;
import java.util.Map;

/**
 * LawBootstrap
 *
 * Charge les définitions STATIQUES des lois :
 * - catégories
 * - slots
 * - laws
 *
 * ✅ Ne résout aucune loi active runtime.
 * ✅ L'état actif par pays est géré dans CountryRuntime + LawService.initForCountry(...)
 */
public final class LawBootstrap {

    private static boolean loaded = false;

    private LawBootstrap() {}

    public static void loadAll(
            ConditionContext ctx,
            PartyContext parties,
            ConditionEvaluator evaluator
    ) {
        if (loaded) {
            System.out.println("[LAWS][BOOT] Already loaded");
            return;
        }

        System.out.println("[LAWS][BOOT] Loading STATIC laws system");

        Map<String, List<String>> categories = LawCategoriesLoader.load();
        LawCategoryRegistry.register(categories);

        // compat signature conservée
        LawDatabase.loadAll(categories);

        loaded = true;

        System.out.println("[LAWS][BOOT] STATIC laws system ready");
    }

    public static boolean isLoaded() {
        return loaded;
    }

    public static void resetForDebugReload() {
        loaded = false;
    }
}