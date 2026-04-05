package fr.example.ministry;

import fr.example.economy.modifier.ModifierContainer;
import fr.example.game.country.CountryRuntime;
import fr.example.modifier.*;
import fr.example.traits.TraitDefinition;
import fr.example.traits.TraitModifierKey;
import fr.example.traits.TraitRegistry;

import java.lang.reflect.Method;
import java.util.*;

public final class MinistryTraitModifierService {

    private MinistryTraitModifierService() {}

    public static void onAssign(
            CountryRuntime country,
            MinistryType ministry,
            fr.example.characters.CharacterData advisor
    ) {
        if (country == null || ministry == null || advisor == null) return;

        // ✅ DEBUG : prouve que les traits sont bien chargés
        System.out.println("[MINISTRY][TRAITS][DEBUG] registry_size="
                + TraitRegistry.snapshot().size());

        ModifierContainer container = country.getModifiers();

        // clean (si replace)
        removeForAdvisorMinistry(container, advisor, ministry);

        List<String> traitIds = getTraitsIds(advisor);

        for (String traitId : traitIds) {

            TraitDefinition trait = TraitRegistry.get(traitId);

            // ✅ DEBUG : prouve qu'un trait est introuvable (typo / non chargé)
            if (trait == null) {
                System.out.println("[MINISTRY][TRAITS][MISS] traitId=" + traitId);
                continue;
            }

            Map<TraitModifierKey, Double> eff =
                    trait.getModifiersForMinistry(ministry);

            if (eff.isEmpty()) continue;

            // id stable pour removeById
            String modifierId = buildModifierId(advisor, ministry, traitId);

            ModifierDefinition def = new ModifierDefinition(modifierId);

            for (Map.Entry<TraitModifierKey, Double> e : eff.entrySet()) {

                TraitModifierKey k = e.getKey();
                double v = e.getValue();

                // Déclare le mode ADD/MUL pour cette key
                ModifierKeyRegistry.register(k.getBaseKey(), k.getMode());

                // Ajoute effect sur la key canonique
                def.addEffect(k.getBaseKey(), v);
            }

            ModifierDatabase.register(def);
            ModifierApplier.applyPermanent(container, modifierId);

            System.out.println("[MINISTRY][TRAITS][APPLY] " + modifierId + " effects=" + eff.size());
        }

        // ✅ DEBUG : prouve ce qui est vraiment dans le container
        System.out.println("[MINISTRY][TRAITS][DEBUG] container_size=" + container.getAll().size());
        for (ModifierInstance mi : container.getAll()) {
            System.out.println("  - " + mi.getId() + " key=" + mi.getKey() + " value=" + mi.getValue());
        }
    }

    public static void onClear(
            CountryRuntime country,
            MinistryType ministry,
            fr.example.characters.CharacterData advisor
    ) {
        if (country == null || ministry == null || advisor == null) return;
        removeForAdvisorMinistry(country.getModifiers(), advisor, ministry);
    }

    private static void removeForAdvisorMinistry(
            ModifierContainer container,
            fr.example.characters.CharacterData advisor,
            MinistryType ministry
    ) {
        if (container == null || advisor == null || ministry == null) return;

        for (String traitId : getTraitsIds(advisor)) {
            container.removeById(buildModifierId(advisor, ministry, traitId));
        }
    }

    private static String buildModifierId(
            fr.example.characters.CharacterData advisor,
            MinistryType ministry,
            String traitId
    ) {
        return "ministry_trait." + safeAdvisorId(advisor) + "." + ministry.name() + "." + traitId;
    }

    private static String safeAdvisorId(fr.example.characters.CharacterData advisor) {
        try {
            Method m = advisor.getClass().getMethod("getId");
            Object v = m.invoke(advisor);
            if (v != null) return v.toString();
        } catch (Exception ignored) {}
        return advisor.toString();
    }

    @SuppressWarnings("unchecked")
    private static List<String> getTraitsIds(fr.example.characters.CharacterData advisor) {

        try {
            Method m = advisor.getClass().getMethod("getTraits");
            Object v = m.invoke(advisor);
            if (v instanceof List<?>) return (List<String>) v;
        } catch (Exception ignored) {}

        try {
            Method m = advisor.getClass().getMethod("getTraitIds");
            Object v = m.invoke(advisor);
            if (v instanceof List<?>) return (List<String>) v;
        } catch (Exception ignored) {}

        return Collections.emptyList();
    }
}
