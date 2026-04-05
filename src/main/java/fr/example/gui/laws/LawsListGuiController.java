package fr.example.gui.laws;

import fr.example.GameContext;
import fr.example.conditions.ConditionContext;
import fr.example.conditions.context.ConditionEvaluator;
import fr.example.conditions.context.PartyContext;
import fr.example.game.country.CountryRuntime;
import fr.example.gui.GuiContext;
import fr.example.laws.*;

import java.util.*;

public final class LawsListGuiController {

    private LawsListGuiController() {}

    private static int selectedIndex = -1;
    private static String currentSlotId = null;

    public static int getSelectedIndex() {
        return selectedIndex;
    }

    public static void setSelectedIndex(int idx) {
        selectedIndex = idx;
        if (selectedIndex < -1) selectedIndex = -1;
    }

    /**
     * Refresh live du slot actuellement ouvert.
     * Utile si la promulgation avance pendant que l'onglet reste ouvert.
     */
    public static void refreshCurrentOpen() {
        if (currentSlotId == null || currentSlotId.isBlank()) return;
        open(currentSlotId);
    }

    public static void open(String slotId) {

        currentSlotId = slotId;

        GuiContext.clearPrefix("laws.list.");

        if (slotId == null || slotId.isBlank()) {
            GuiContext.set("laws.list.count", "0");
            seedSelected(false, "Click: -", "Enact: -", "Days: -", "Support: -");
            return;
        }

        LawSlot slot = LawDatabase.getSlot(slotId);
        if (slot == null) {
            GuiContext.set("laws.list.count", "0");
            seedSelected(false, "Click: -", "Enact: -", "Days: -", "Support: -");
            return;
        }

        CountryRuntime country = GameContext.getPlayerCountry();
        LawEnactmentState enactment =
                (country != null) ? LawEnactmentService.getOrNull(country, slotId) : null;

        PartyContext parties =
                country != null
                        ? country.getPartyContext()
                        : null;

        ConditionContext condCtx =
                GameContext.getWorld() != null
                        ? GameContext.getWorld().getConditionContext()
                        : null;

        ConditionEvaluator evaluator =
                GameContext.getWorld() != null
                        ? GameContext.getWorld().getConditionEvaluator()
                        : null;

        GuiContext.set("laws.list.slot_id", slotId);
        GuiContext.set("laws.list.slot_name", slot.getSlotId());

        GuiContext.set("laws.list.category_id", findCategoryIdForSlot(slotId));
        GuiContext.set("laws.list.category_name", findCategoryDisplayNameForSlot(slotId));

        GuiContext.set("laws.list.slot_enacting", enactment != null ? "true" : "false");
        GuiContext.set(
                "laws.list.slot_enacting_law_id",
                enactment != null ? safe(enactment.getLawId()) : ""
        );

        Map<String, Law> byId = new HashMap<>();
        for (Law l : slot.getLaws()) {
            if (l != null && l.getId() != null && !l.getId().isBlank()) {
                byId.put(l.getId(), l);
            }
        }

        List<String> rankedIds =
                LawPreferenceService.sortLawIdsForCountry(
                        parties,
                        slotId,
                        LawPreferenceService.WeightMode.POLITICAL_FORCE
                );

        if (rankedIds == null || rankedIds.isEmpty()) {
            rankedIds = new ArrayList<>();
            for (Law l : slot.getLaws()) {
                if (l != null && l.getId() != null && !l.getId().isBlank()) {
                    rankedIds.add(l.getId());
                }
            }
        }

        Map<String, Integer> scores =
                LawPreferenceService.getLawScoresForCountry(
                        parties,
                        slotId,
                        LawPreferenceService.WeightMode.POLITICAL_FORCE
                );

        String activeLawId =
                (country != null) ? country.getActiveLawId(slotId) : null;

        int outIndex = 0;

        if (selectedIndex >= rankedIds.size()) selectedIndex = -1;

        for (String lawId : rankedIds) {

            Law law = byId.get(lawId);
            if (law == null) continue;

            boolean conditionsMet = true;
            if (condCtx != null && parties != null && evaluator != null) {
                conditionsMet = law.conditionsMatch(condCtx, parties, evaluator);
            }

            int score = scores.getOrDefault(lawId, 0);

            System.out.println("[LAWS_LIST][GUI] calling COUNTRY overload slot="
                    + slotId + " law=" + lawId
                    + " country=" + (country == null ? "null" : country.getId()));

            int politicalSupportPercent =
                    LawPreferenceService.computeLawSupportPercent(
                            country,
                            parties,
                            slotId,
                            lawId,
                            LawPreferenceService.WeightMode.POLITICAL_FORCE
                    );

            boolean hasSupport =
                    politicalSupportPercent >= LawPreferenceService.DEFAULT_ENACT_SUPPORT_REQUIRED;

            boolean active = (activeLawId != null && activeLawId.equals(lawId));
            boolean selected = (outIndex == selectedIndex);

            boolean enacting =
                    enactment != null
                            && lawId.equalsIgnoreCase(enactment.getLawId());

            boolean enactingOnly = enacting;
            boolean activeOnly = active && !enactingOnly;
            boolean selectedOnly = selected && !activeOnly && !enactingOnly;

            int progress = 0;
            int remainingDays = 0;
            int totalDays = Math.max(0, law.getDaysToEnact());

            if (enacting) {
                remainingDays = Math.max(0, enactment.getRemainingDays());
                if (enactment.getTotalDays() > 0) {
                    totalDays = Math.max(0, enactment.getTotalDays());
                }

                if (totalDays > 0) {
                    int done = Math.max(0, totalDays - remainingDays);
                    if (done > totalDays) done = totalDays;
                    progress = (int) Math.round((done * 100.0) / totalDays);
                    progress = Math.max(0, Math.min(100, progress));
                }
            }

            boolean slotBusy = enactment != null;
            boolean canEnact = conditionsMet && hasSupport && !active && !slotBusy;

            long clickInf = Math.max(0L, law.getOnClickInfluenceCost());
            long clickAp = Math.max(0L, law.getOnClickApCost());
            long enactInf = Math.max(0L, law.getOnEnactInfluenceCost());
            long enactAp = Math.max(0L, law.getOnEnactApCost());
            int days = Math.max(0, law.getDaysToEnact());

            GuiContext.set("laws.list." + outIndex + ".id", lawId);
            GuiContext.set("laws.list." + outIndex + ".name", law.getName());

            GuiContext.set(
                    "laws.list." + outIndex + ".icon",
                    (law.getIcon() != null && !law.getIcon().isBlank())
                            ? law.getIcon()
                            : "textures/laws/unknown_law.png"
            );

            GuiContext.set(
                    "laws.list." + outIndex + ".click_cost_text",
                    "Click: PI " + clickInf + ", AP " + clickAp
            );
            GuiContext.set(
                    "laws.list." + outIndex + ".enact_cost_text",
                    "Enact: PI " + enactInf + ", AP " + enactAp
            );
            GuiContext.set(
                    "laws.list." + outIndex + ".days_text",
                    "Days: " + days
            );

            GuiContext.set("laws.list." + outIndex + ".support_score", Integer.toString(score));
            GuiContext.set("laws.list." + outIndex + ".support_percent", Integer.toString(politicalSupportPercent));
            GuiContext.set("laws.list." + outIndex + ".support_text", "Support: " + politicalSupportPercent + "%");

            GuiContext.set("laws.list." + outIndex + ".conditions_met", conditionsMet ? "true" : "false");
            GuiContext.set("laws.list." + outIndex + ".has_support", hasSupport ? "true" : "false");
            GuiContext.set("laws.list." + outIndex + ".enabled", canEnact ? "true" : "false");
            GuiContext.set("laws.list." + outIndex + ".can_enact", canEnact ? "true" : "false");

            GuiContext.set("laws.list." + outIndex + ".active", active ? "true" : "false");
            GuiContext.set("laws.list." + outIndex + ".selected", selected ? "true" : "false");
            GuiContext.set("laws.list." + outIndex + ".enacting", enacting ? "true" : "false");

            GuiContext.set("laws.list." + outIndex + ".enacting_only", enactingOnly ? "true" : "false");
            GuiContext.set("laws.list." + outIndex + ".active_only", activeOnly ? "true" : "false");
            GuiContext.set("laws.list." + outIndex + ".selected_only", selectedOnly ? "true" : "false");

            GuiContext.set("laws.list." + outIndex + ".enact_progress", Integer.toString(progress));
            GuiContext.set("laws.list." + outIndex + ".remaining_days", Integer.toString(remainingDays));
            GuiContext.set("laws.list." + outIndex + ".total_days", Integer.toString(totalDays));
            GuiContext.set(
                    "laws.list." + outIndex + ".progress_text",
                    enacting
                            ? ("Progress: " + progress + "% (" + remainingDays + " days left)")
                            : "Progress: 0%"
            );

            StringBuilder tip = new StringBuilder();
            tip.append("Political support: ").append(politicalSupportPercent).append("%");
            tip.append("\nPreference score: ").append(score);
            tip.append("\nClick: PI ").append(clickInf).append(", AP ").append(clickAp);
            tip.append("\nEnact: PI ").append(enactInf).append(", AP ").append(enactAp);
            tip.append("\nDays: ").append(days);

            if (active) tip.append("\nActive");

            if (enacting) {
                tip.append("\nPromulgation in progress: ").append(progress).append("%");
                tip.append("\nDays remaining: ").append(remainingDays).append("/").append(totalDays);
            }

            if (!conditionsMet) tip.append("\nConditions not met");

            if (!hasSupport) {
                tip.append("\nInsufficient political support (< ")
                        .append(LawPreferenceService.DEFAULT_ENACT_SUPPORT_REQUIRED)
                        .append("%)");
            }

            if (slotBusy && !enacting) {
                tip.append("\nAnother law is already enacting on this slot");
            }

            GuiContext.set("laws.list." + outIndex + ".tooltip", tip.toString());

            outIndex++;
        }

        GuiContext.set("laws.list.count", Integer.toString(outIndex));

        if (selectedIndex >= 0 && selectedIndex < outIndex) {
            boolean selEnabled = "true".equalsIgnoreCase(
                    GuiContext.get("laws.list." + selectedIndex + ".can_enact")
            );

            String clickCostText = GuiContext.get("laws.list." + selectedIndex + ".click_cost_text");
            String enactCostText = GuiContext.get("laws.list." + selectedIndex + ".enact_cost_text");
            String daysText = GuiContext.get("laws.list." + selectedIndex + ".days_text");
            String supportText = GuiContext.get("laws.list." + selectedIndex + ".support_text");

            seedSelected(
                    selEnabled,
                    safeOr(clickCostText, "Click: -"),
                    safeOr(enactCostText, "Enact: -"),
                    safeOr(daysText, "Days: -"),
                    safeOr(supportText, "Support: -")
            );
        } else {
            seedSelected(false, "Click: -", "Enact: -", "Days: -", "Support: -");
        }

        System.out.println(
                "[LAWS][GUI][LIST] slot=" + slotId
                        + " displayed=" + outIndex
                        + " active=" + (activeLawId == null ? "none" : activeLawId)
                        + " selectedIndex=" + selectedIndex
                        + " enactmentLaw=" + (enactment == null ? "none" : enactment.getLawId())
                        + " enacting=" + (enactment != null)
        );
    }

    private static void seedSelected(
            boolean enabled,
            String clickCostText,
            String enactCostText,
            String daysText,
            String supportText
    ) {
        GuiContext.set("laws.list.selected.enabled", enabled ? "true" : "false");
        GuiContext.set("laws.list.selected.can_enact", enabled ? "true" : "false");
        GuiContext.set("laws.list.selected.click_cost_text", clickCostText);
        GuiContext.set("laws.list.selected.enact_cost_text", enactCostText);
        GuiContext.set("laws.list.selected.days_text", daysText);
        GuiContext.set("laws.list.selected.support_text", supportText);
    }

    private static String findCategoryIdForSlot(String slotId) {
        if (slotId == null) return "unknown";

        Map<String, List<String>> cats = LawCategoryRegistry.getAll();
        for (Map.Entry<String, List<String>> e : cats.entrySet()) {
            List<String> slots = e.getValue();
            if (slots != null && slots.contains(slotId)) {
                return e.getKey();
            }
        }
        return "unknown";
    }

    private static String findCategoryDisplayNameForSlot(String slotId) {
        String cat = findCategoryIdForSlot(slotId);
        if (cat == null || cat.isBlank()) return "Laws";
        return cat;
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    private static String safeOr(String s, String def) {
        return (s == null || s.isBlank()) ? def : s;
    }
}