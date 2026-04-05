package fr.example.laws;

import fr.example.GameContext;
import fr.example.characters.CharacterAssignmentService;
import fr.example.conditions.ConditionContext;
import fr.example.conditions.context.ConditionEvaluator;
import fr.example.conditions.context.PartyContext;
import fr.example.effects.cost.AdminPointsCost;
import fr.example.effects.cost.Cost;
import fr.example.effects.cost.PoliticalInfluenceCost;
import fr.example.game.country.CountryRuntime;

public final class LawService {

    private LawService() {}

    // =================================================
    // INIT COUNTRY (DEFAULTS PAR PAYS)
    // =================================================
    public static void initForCountry(
            CountryRuntime country,
            ConditionContext ctx,
            PartyContext parties,
            ConditionEvaluator evaluator
    ) {
        if (country == null) return;

        System.out.println("[LAWS][SERVICE] Applying default laws for " + country.getId());

        for (LawSlot slot : LawDatabase.getAllSlots()) {
            if (slot == null) continue;

            injectGovernmentIntoCtx(country, ctx);

            Law resolved = null;
            try {
                resolved = slot.resolveDefaultLaw(ctx, parties, evaluator);
            } catch (Throwable t) {
                System.err.println("[LAWS][SERVICE][ERROR] resolveDefaultLaw slot=" + slot.getSlotId() + " : " + t);
            }

            if (resolved == null) {
                System.out.println("[LAWS][SERVICE] slot=" + slot.getSlotId() + " active=none");
                continue;
            }

            if (ctx != null && parties != null && evaluator != null
                    && !resolved.conditionsMatch(ctx, parties, evaluator)) {

                System.out.println("[LAWS][SERVICE][SKIP] slot=" + slot.getSlotId()
                        + " active=" + resolved.getId()
                        + " (conditions not met)");
                continue;
            }

            applyResolvedLawNoRebuild(country, slot.getSlotId(), resolved);

            System.out.println("[LAWS][SERVICE] slot=" + slot.getSlotId() + " active=" + resolved.getId());
        }

        // Une seule reconstruction finale des personnages/institutions
        CharacterAssignmentService.initForCountry(country);
    }

    // =================================================
    // ACTIVE LAW HELPERS (PAR PAYS)
    // =================================================
    public static Law getActiveLaw(CountryRuntime country, String slotId) {
        if (country == null || slotId == null || slotId.isBlank()) return null;

        String lawId = country.getActiveLawId(slotId);
        if (lawId == null || lawId.isBlank()) return null;

        LawSlot slot = LawDatabase.getSlot(slotId);
        if (slot == null) return null;

        return slot.findLawById(lawId);
    }

    public static boolean isLawActive(CountryRuntime country, String slotId, String lawId) {
        if (country == null || slotId == null || lawId == null) return false;
        String active = country.getActiveLawId(slotId);
        return active != null && active.equalsIgnoreCase(lawId);
    }

    // =================================================
    // APPLY LAW (USER ACTION)
    // =================================================
    public static void applyLaw(
            String slotId,
            Law law,
            ConditionContext ctx,
            PartyContext parties,
            ConditionEvaluator evaluator
    ) {
        LawSlot slot = LawDatabase.getSlot(slotId);
        if (slot == null) return;
        if (law == null) return;

        CountryRuntime country = GameContext.getPlayerCountry();
        if (country == null) return;

        injectGovernmentIntoCtx(country, ctx);

        if (ctx != null && parties != null && evaluator != null) {
            if (!law.conditionsMatch(ctx, parties, evaluator)) {
                System.out.println("[LAWS][SERVICE][DENY] conditions not met slot=" + slotId + " law=" + law.getId());
                return;
            }
        }

        if (!payEnactCosts(country, law)) {
            System.out.println("[LAWS][SERVICE][DENY] Cannot pay enact cost for law=" + law.getId() + " slot=" + slotId);
            return;
        }

        applyResolvedLawNoRebuild(country, slotId, law);
        CharacterAssignmentService.initForCountry(country);

        System.out.println("[LAWS][SERVICE] Applied law " + law.getId() + " on slot " + slotId);
    }

    // =================================================
    // APPLY LAW BY ID (EVENTS / DECISIONS / SCRIPTS)
    // =================================================
    public static boolean applyLawById(
            CountryRuntime country,
            String slotId,
            String lawId,
            ConditionContext ctx,
            PartyContext parties,
            ConditionEvaluator evaluator,
            boolean ignoreCost
    ) {
        if (country == null) return false;
        if (slotId == null || slotId.isBlank()) return false;
        if (lawId == null || lawId.isBlank()) return false;

        LawSlot slot = LawDatabase.getSlot(slotId);
        if (slot == null) {
            System.err.println("[LAWS][APPLY_BY_ID] slot not found: " + slotId);
            return false;
        }

        Law target = slot.findLawById(lawId);
        if (target == null) {
            System.err.println("[LAWS][APPLY_BY_ID] law not found: " + lawId + " in slot=" + slotId);
            return false;
        }

        injectGovernmentIntoCtx(country, ctx);

        // ✅ Les conditions sont indépendantes du coût
        if (ctx != null && parties != null && evaluator != null) {
            if (!target.conditionsMatch(ctx, parties, evaluator)) {
                System.err.println("[LAWS][APPLY_BY_ID] conditions not met: slot=" + slotId + " law=" + lawId);
                return false;
            }
        }

        if (!ignoreCost) {
            if (!payEnactCosts(country, target)) {
                System.err.println("[LAWS][APPLY_BY_ID] cannot pay enact cost: slot=" + slotId + " law=" + lawId);
                return false;
            }
        }

        applyResolvedLawNoRebuild(country, slotId, target);
        CharacterAssignmentService.initForCountry(country);

        System.out.println("[LAWS][APPLY_BY_ID] OK country=" + country.getId()
                + " slot=" + slotId + " law=" + lawId
                + " ignoreCost=" + ignoreCost);

        return true;
    }

    // =================================================
    // APPLY STARTING LAW BY ID (BOOTSTRAP / COUNTRY JSON)
    // - pas de coût
    // - pas de check de conditions
    // - pas de rebuild immédiat
    // =================================================
    public static boolean applyStartingLawById(
            CountryRuntime country,
            String slotId,
            String lawId
    ) {
        if (country == null) return false;
        if (slotId == null || slotId.isBlank()) return false;
        if (lawId == null || lawId.isBlank()) return false;

        LawSlot slot = LawDatabase.getSlot(slotId);
        if (slot == null) {
            System.err.println("[LAWS][START] slot not found: " + slotId);
            return false;
        }

        Law target = slot.findLawById(lawId);
        if (target == null) {
            System.err.println("[LAWS][START] law not found: " + lawId + " in slot=" + slotId);
            return false;
        }

        applyResolvedLawNoRebuild(country, slotId, target);

        System.out.println("[LAWS][START] OK country=" + country.getId()
                + " slot=" + slotId
                + " law=" + lawId);

        return true;
    }

    // =================================================
    // COST HELPERS
    // =================================================
    private static boolean payEnactCosts(CountryRuntime country, Law law) {
        if (country == null || law == null) return false;

        long influence = Math.max(0L, law.getOnEnactInfluenceCost());
        long ap = Math.max(0L, law.getOnEnactApCost());

        if (influence <= 0 && ap <= 0) return true;

        Cost c1 = (influence > 0) ? new PoliticalInfluenceCost(influence) : null;
        Cost c2 = (ap > 0) ? new AdminPointsCost(ap) : null;

        if (c1 != null && !c1.canPay(country)) return false;
        if (c2 != null && !c2.canPay(country)) return false;

        if (c1 != null) c1.apply(country);
        if (c2 != null) c2.apply(country);

        System.out.println("[LAW COST][ENACT] law=" + law.getId()
                + " influence=" + influence
                + " ap=" + ap);

        return true;
    }

    // =================================================
    // INTERNAL
    // =================================================
    private static void injectGovernmentIntoCtx(CountryRuntime country, ConditionContext ctx) {
        if (country == null || ctx == null) return;

        try {
            ctx.setGovernmentRepresentation(country.getGovernmentRepresentation());
            ctx.setGovernmentExecutive(country.getGovernmentExecutive());
            ctx.setGovernmentSuffrage(country.getGovernmentSuffrage());
            ctx.setGovernmentPartySystem(country.getGovernmentPartySystem());
        } catch (Throwable t) {
            // no crash
        }
    }

    private static void applyResolvedLawNoRebuild(
            CountryRuntime country,
            String slotId,
            Law target
    ) {
        if (country == null || slotId == null || slotId.isBlank() || target == null) return;

        country.setActiveLawId(slotId, target.getId());
        LawEffectService.apply(country, slotId, target);
        LawInstitutionRoleEffectApplier.apply(country, target);
    }
}