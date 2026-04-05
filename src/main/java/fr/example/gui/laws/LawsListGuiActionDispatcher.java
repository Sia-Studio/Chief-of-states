package fr.example.gui.laws;

import fr.example.GameContext;
import fr.example.conditions.ConditionContext;
import fr.example.conditions.context.ConditionEvaluator;
import fr.example.conditions.context.PartyContext;
import fr.example.game.country.CountryRuntime;
import fr.example.gui.GuiContext;
import fr.example.laws.*;

public final class LawsListGuiActionDispatcher {

    private LawsListGuiActionDispatcher() {}

    public static void handle(String action, String arg) {

        if (action == null || action.isBlank()) return;
        String a = action.trim();

        if (a.startsWith("laws_list.select.")) {
            String idxStr = a.substring("laws_list.select.".length());
            int idx = parseIntSafe(idxStr, -1);
            LawsListGuiController.setSelectedIndex(idx);

            String slotId = GuiContext.get("laws.list.slot_id");
            if (slotId != null && !slotId.isBlank()) {
                LawsListGuiController.open(slotId);
            }
            return;
        }

        if ("laws_list.enact_selected".equals(a)) {

            String slotId = GuiContext.get("laws.list.slot_id");
            if (slotId == null || slotId.isBlank()) {
                System.out.println("[LAWS_LIST][ENACT][DENY] slotId blank");
                return;
            }

            int sel = LawsListGuiController.getSelectedIndex();
            if (sel < 0) {
                System.out.println("[LAWS_LIST][ENACT][DENY] no selection");
                return;
            }

            String lawId = GuiContext.get("laws.list." + sel + ".id");
            if (lawId == null || lawId.isBlank()) {
                System.out.println("[LAWS_LIST][ENACT][DENY] selected lawId blank");
                return;
            }

            LawSlot slot = LawDatabase.getSlot(slotId);
            if (slot == null) {
                System.out.println("[LAWS_LIST][ENACT][DENY] slot not found: " + slotId);
                return;
            }

            Law target = slot.findLawById(lawId);
            if (target == null) {
                System.out.println("[LAWS_LIST][ENACT][DENY] law not found: " + lawId + " slot=" + slotId);
                return;
            }

            CountryRuntime country = GameContext.getPlayerCountry();
            if (country == null) {
                System.out.println("[LAWS_LIST][ENACT][DENY] player country null");
                return;
            }

            PartyContext parties = country.getPartyContext();

            ConditionContext condCtx =
                    GameContext.getWorld() != null
                            ? GameContext.getWorld().getConditionContext()
                            : null;

            ConditionEvaluator evaluator =
                    GameContext.getWorld() != null
                            ? GameContext.getWorld().getConditionEvaluator()
                            : null;

            if (LawService.isLawActive(country, slotId, lawId)) {
                System.out.println("[LAWS_LIST][ENACT][DENY] already active slot="
                        + slotId + " law=" + lawId);
                LawsListGuiController.open(slotId);
                return;
            }

            LawEnactmentState currentEnact = LawEnactmentService.getOrNull(country, slotId);
            if (currentEnact != null) {
                System.out.println("[LAWS_LIST][ENACT][DENY] slot busy slot="
                        + slotId + " running=" + currentEnact.getLawId());
                LawsListGuiController.open(slotId);
                return;
            }

            boolean conditionsMet = true;
            if (condCtx != null && parties != null && evaluator != null) {
                conditionsMet = target.conditionsMatch(condCtx, parties, evaluator);
            }
            if (!conditionsMet) {
                System.out.println("[LAWS_LIST][ENACT][DENY] conditions not met slot="
                        + slotId + " law=" + lawId);
                LawsListGuiController.open(slotId);
                return;
            }

            int supportPercent = LawPreferenceService.computeLawSupportPercent(
                    country,
                    parties,
                    slotId,
                    lawId,
                    LawPreferenceService.WeightMode.POLITICAL_FORCE
            );

            if (supportPercent < LawPreferenceService.DEFAULT_ENACT_SUPPORT_REQUIRED) {
                System.out.println("[LAWS_LIST][ENACT][DENY] insufficient support slot="
                        + slotId + " law=" + lawId
                        + " support=" + supportPercent + "%"
                        + " required=" + LawPreferenceService.DEFAULT_ENACT_SUPPORT_REQUIRED + "%");
                LawsListGuiController.open(slotId);
                return;
            }

            if (!LawEnactmentService.payOnClickCost(country, target)) {
                System.out.println("[LAWS_LIST][ENACT][DENY] cannot pay click cost slot="
                        + slotId + " law=" + lawId
                        + " clickCost=" + target.getOnClickCost());
                LawsListGuiController.open(slotId);
                return;
            }

            boolean ok = LawEnactmentService.startEnact(
                    country,
                    slotId,
                    target,
                    true
            );

            System.out.println("[LAWS_LIST][ENACT] slot=" + slotId
                    + " law=" + lawId
                    + " support=" + supportPercent + "%"
                    + " ok=" + ok);

            LawsListGuiController.open(slotId);
            return;
        }

        System.out.println("[LAWS_LIST][ACTION] Unknown action: " + a);
    }

    private static int parseIntSafe(String s, int def) {
        try { return Integer.parseInt(s.trim()); }
        catch (Exception ignored) { return def; }
    }
}