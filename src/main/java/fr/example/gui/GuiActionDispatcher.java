// file: src/main/java/fr/example/gui/GuiActionDispatcher.java
package fr.example.gui;

import fr.example.GameContext;
import fr.example.GameState;
import fr.example.GameStateManager;
import fr.example.decisions.gui.DecisionGuiActionDispatcher;
import fr.example.diplomacy.DiplomacyGuiActionDispatcher;
import fr.example.events.gui.EventGuiActionDispatcher;
import fr.example.gui.advisors.AdvisorGuiActionDispatcher;
import fr.example.gui.buildings.BuildingsGuiActionDispatcher;
import fr.example.gui.characters.CharactersGuiActionDispatcher;
import fr.example.gui.coalitions.CoalitionGuiActionDispatcher;
import fr.example.gui.diplomacy.DiplomacyPartiesGuiController;
import fr.example.gui.economy.EconomyGuiActionDispatcher;
import fr.example.gui.laws.LawsGuiActionDispatcher;
import fr.example.gui.laws.LawsListGuiActionDispatcher;
import fr.example.gui.market.MarketGuiActionDispatcher;
import fr.example.gui.market.MarketTradeGuiActionDispatcher;
import fr.example.gui.nationalsituation.NationalSituationGuiController;
import fr.example.gui.nationalprojects.NationalProjectsGuiActionDispatcher;
import fr.example.gui.parties.PartiesGuiActionDispatcher;
import fr.example.gui.retrocede.RetrocedeGuiActionDispatcher;
import fr.example.gui.territories.TerritoriesGuiActionDispatcher;
import fr.example.map.MapRenderSettings;
import fr.example.map.country.selection.CountrySelectionController;
import fr.example.time.TimeGuiActionDispatcher;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class GuiActionDispatcher {

    private GuiActionDispatcher() {}

    public static void update(Set<String> clicked) {

        if (clicked == null || clicked.isEmpty()) return;

        List<String> actions = normalize(clicked);
        if (actions.isEmpty()) return;

        String chosen = chooseBestAction(actions);
        if (chosen == null) return;

        System.out.println("[GAD] dispatch=" + chosen);

        if ("play_game".equals(chosen)) {
            CountrySelectionController.confirm();
            GameStateManager.set(GameState.IN_GAME);
            return;
        }

        if ("map.overlay.political.disable".equals(chosen)) {
            MapRenderSettings.disablePoliticalOverlay();
            return;
        }

        if ("map.overlay.political.enable".equals(chosen)) {
            MapRenderSettings.enablePoliticalOverlay();
            return;
        }

        if ("close.tab".equals(chosen) || "close_tab".equals(chosen)) {
            GuiOverlayManager.closeTab();
            AdvisorGuiActionDispatcher.handle("close_tab", null);
            return;
        }

        if (chosen.startsWith("event.option_")
                || "close.popup".equals(chosen)
                || "close_popup".equals(chosen)
                || "minimize.popup".equals(chosen)
                || "minimize_popup".equals(chosen)) {
            EventGuiActionDispatcher.handle(chosen);
            return;
        }

        if (chosen.startsWith("time.")) {
            TimeGuiActionDispatcher.handle(chosen, GameContext.getTimeEngine());
            return;
        }

        if (chosen.startsWith("character.open.")) {
            CharactersGuiActionDispatcher.handle(chosen);
            return;
        }

        if (chosen.startsWith("diplo.party.open.")) {
            String partyId = chosen.substring("diplo.party.open.".length()).trim();
            if (!partyId.isEmpty()) {
                DiplomacyPartiesGuiController.openParty(partyId);
                GuiManager.openTab("diplomacy_parties");
            }
            return;
        }

        if (chosen.startsWith("diplo.")) {
            DiplomacyGuiActionDispatcher.handle(chosen);
            return;
        }

        if (chosen.startsWith("retrocede.")) {
            RetrocedeGuiActionDispatcher.handle(chosen);
            return;
        }

        if (chosen.startsWith("open_tab.")) {
            handleOpenTab(chosen);
            return;
        }

        if ("open.policy".equals(chosen)) {
            GuiManager.open("policy");
            return;
        }

        if ("open.national_projects".equals(chosen)
                || chosen.startsWith("open.national_projects.")) {
            GuiManager.open("national_projects");
            return;
        }

        if ("buildings_open".equals(chosen)) {
            GuiManager.open("buildings");
            return;
        }
        if (chosen.startsWith("buildings.")) {
            BuildingsGuiActionDispatcher.handle(chosen);
            return;
        }

        if ("open.market".equals(chosen)) {
            MarketGuiActionDispatcher.handle("market.open", null);
            return;
        }
        if ("open.market_trade".equals(chosen)) {
            MarketTradeGuiActionDispatcher.handle("market_trade.open", null);
            return;
        }

        if (chosen.startsWith("market.")) {
            dispatchMarket(chosen);
            return;
        }

        if (chosen.startsWith("market_trade.")) {
            dispatchMarketTrade(chosen);
            return;
        }

        if (chosen.startsWith("economy.")) {
            dispatchEconomy(chosen);
            return;
        }

        if (chosen.startsWith("territories.")) {
            TerritoriesGuiActionDispatcher.handle(chosen);
            return;
        }

        if ("open.army".equals(chosen)) {
            fr.example.gui.GuiManager.open("army");
            fr.example.gui.army.ArmyGuiController.onOpen();
            return;
        }
        if (chosen.startsWith("army.")) {
            fr.example.gui.army.ArmyGuiActionDispatcher.handle(chosen, null);
            return;
        }

        if (isDecisionsAction(chosen)) {
            dispatchDecisions(chosen);
            return;
        }

        if (isLawsAction(chosen)) {
            dispatchLaws(chosen);
            return;
        }

        if (isAdvisorsAction(chosen)) {
            dispatchAdvisors(chosen);
            return;
        }

        if (chosen.startsWith("np.select.")
                || chosen.startsWith("np.start.")
                || chosen.startsWith("np.complete.")
                || "np.popup.close".equals(chosen)
                || "np.start_selected".equals(chosen)
                || "np.start".equals(chosen)) {
            NationalProjectsGuiActionDispatcher.handle(chosen);
            return;
        }

        if (isCoalitionAction(chosen)) {
            CoalitionGuiActionDispatcher.handle(chosen);
            return;
        }

        if (isPartiesAction(chosen)) {
            PartiesGuiActionDispatcher.handle(chosen);
            return;
        }

        if (chosen.startsWith("open.")) {
            GuiManager.open(chosen.substring("open.".length()));
            return;
        }
        if (chosen.startsWith("close.")) {
            GuiManager.close();
        }
    }

    private static void dispatchEconomy(String raw) {
        String action = raw;
        String arg = null;

        int lastDot = raw.lastIndexOf('.');
        if (lastDot > 0 && lastDot < raw.length() - 1) {
            String suffix = raw.substring(lastDot + 1);
            boolean isNumber = suffix.chars().allMatch(Character::isDigit);
            if (isNumber) {
                action = raw.substring(0, lastDot);
                arg = suffix;
            }
        }

        EconomyGuiActionDispatcher.handle(action, arg);
    }

    private static String chooseBestAction(List<String> actions) {

        String a = findExact(actions, "play_game");
        if (a != null) return a;

        a = findExact(actions,
                "map.overlay.political.disable",
                "map.overlay.political.enable");
        if (a != null) return a;

        a = findExact(actions, "close.tab", "close_tab");
        if (a != null) return a;

        a = findPrefix(actions, "event.option_");
        if (a != null) return a;

        a = findExact(actions, "close.popup", "close_popup");
        if (a != null) return a;

        a = findExact(actions, "minimize.popup", "minimize_popup");
        if (a != null) return a;

        a = findPrefix(actions, "time.");
        if (a != null) return a;

        a = findPrefix(actions, "character.open.");
        if (a != null) return a;

        a = findPrefix(actions, "diplo.party.open.");
        if (a != null) return a;

        a = findPrefix(actions, "diplo.");
        if (a != null) return a;

        a = findPrefix(actions, "retrocede.");
        if (a != null) return a;

        a = findPrefix(actions, "open_tab.");
        if (a != null) return a;

        a = findExact(actions, "open.policy");
        if (a != null) return a;

        a = findExact(actions, "open.market_trade", "open.market");
        if (a != null) return a;

        a = findExact(actions, "open.national_projects");
        if (a != null) return a;
        a = findPrefix(actions, "open.national_projects.");
        if (a != null) return a;

        a = findExact(actions, "np.popup.close", "np.start_selected", "np.start");
        if (a != null) return a;

        a = findPrefix(actions, "np.complete.");
        if (a != null) return a;

        a = findPrefix(actions, "np.start.");
        if (a != null) return a;

        a = findPrefix(actions, "np.select.");
        if (a != null) return a;

        a = findExact(actions, "buildings_open");
        if (a != null) return a;

        a = findPrefix(actions, "buildings.");
        if (a != null) return a;

        a = findPrefix(actions, "market_trade.");
        if (a != null) return a;

        a = findPrefix(actions, "market.");
        if (a != null) return a;

        a = findPrefix(actions, "economy.");
        if (a != null) return a;

        a = findPrefix(actions, "territories.");
        if (a != null) return a;

        a = findDecisionsBest(actions);
        if (a != null) return a;

        a = findLawsBest(actions);
        if (a != null) return a;

        a = findAdvisorsBest(actions);
        if (a != null) return a;

        a = findCoalitionBest(actions);
        if (a != null) return a;

        a = findPartiesBest(actions);
        if (a != null) return a;

        a = findPrefix(actions, "open.");
        if (a != null) return a;

        a = findPrefix(actions, "close.");
        if (a != null) return a;

        System.out.println("[GAD] clicked=" + actions);
        return null;
    }

    private static List<String> normalize(Set<String> clicked) {
        List<String> out = new ArrayList<>();
        for (String s : clicked) {
            if (s == null) continue;
            String r = s.trim();
            if (!r.isEmpty()) out.add(r);
        }
        out.sort(String::compareTo);
        return out;
    }

    private static void handleOpenTab(String raw) {
        String tab = raw.substring("open_tab.".length()).trim();

        switch (tab) {
            case "decisions" -> DecisionGuiActionDispatcher.handle("decisions_open.decisions_categories", null);
            case "laws" -> LawsGuiActionDispatcher.handle("open_tab.laws", null);
            case "advisors" -> AdvisorGuiActionDispatcher.handle("open_slots", null);

            case "national_situation" -> {
                GuiManager.openTab("national_situation");
                NationalSituationGuiController.onOpen();
            }

            case "parties" -> GuiManager.openTab("parties");
            case "retrocede" -> GuiManager.openTab("retrocede");

            default -> {
                if (!tab.isEmpty()) GuiManager.openTab(tab);
            }
        }
    }

    private static void dispatchMarket(String raw) {
        String action = raw;
        String arg = null;

        int lastDot = raw.lastIndexOf('.');
        if (lastDot > 0 && lastDot < raw.length() - 1) {
            String suffix = raw.substring(lastDot + 1);
            boolean isNumber = suffix.chars().allMatch(Character::isDigit);
            if (isNumber) {
                action = raw.substring(0, lastDot);
                arg = suffix;
            }
        }

        MarketGuiActionDispatcher.handle(action, arg);
    }

    private static void dispatchMarketTrade(String raw) {
        String action = raw;
        String arg = null;

        int lastDot = raw.lastIndexOf('.');
        if (lastDot > 0 && lastDot < raw.length() - 1) {
            String suffix = raw.substring(lastDot + 1);
            boolean isNumber = suffix.chars().allMatch(Character::isDigit);
            if (isNumber) {
                action = raw.substring(0, lastDot);
                arg = suffix;
            }
        }

        MarketTradeGuiActionDispatcher.handle(action, arg);
    }

    private static boolean isDecisionsAction(String s) {
        return s.equals("decisions_open.decisions_categories")
                || s.equals("back.to.categories")
                || s.startsWith("decision_categories.select_category.")
                || s.startsWith("decisions.take.")
                || s.startsWith("decision_categories.")
                || s.startsWith("decisions.");
    }

    private static String findDecisionsBest(List<String> actions) {
        String a = findExact(actions, "decisions_open.decisions_categories");
        if (a != null) return a;

        a = findExact(actions, "back.to.categories");
        if (a != null) return a;

        a = findPrefix(actions, "decision_categories.select_category.");
        if (a != null) return a;

        a = findPrefix(actions, "decisions.take.");
        if (a != null) return a;

        a = findPrefix(actions, "decision_categories.");
        if (a != null) return a;

        return findPrefix(actions, "decisions.");
    }

    private static void dispatchDecisions(String raw) {
        if (raw.startsWith("decision_categories.select_category.")) {
            String arg = raw.substring("decision_categories.select_category.".length());
            DecisionGuiActionDispatcher.handle("decision_categories.select_category", arg);
            return;
        }

        if (raw.startsWith("decisions.take.")) {
            String arg = raw.substring("decisions.take.".length());
            DecisionGuiActionDispatcher.handle("decisions.take", arg);
            return;
        }

        DecisionGuiActionDispatcher.handle(raw, null);
    }

    private static boolean isLawsAction(String s) {
        return s.equals("open_tab.laws")
                || s.startsWith("laws.open_list.")
                || s.startsWith("laws_list.")
                || s.startsWith("laws.");
    }

    private static String findLawsBest(List<String> actions) {

        String a = findExact(actions, "laws_list.enact_selected");
        if (a != null) return a;

        a = findPrefix(actions, "laws_list.select.");
        if (a != null) return a;

        a = findExact(actions, "open_tab.laws");
        if (a != null) return a;

        a = findPrefix(actions, "laws.open_list.");
        if (a != null) return a;

        a = findPrefix(actions, "laws_list.");
        if (a != null) return a;

        return findPrefix(actions, "laws.");
    }

    private static void dispatchLaws(String raw) {
        if ("open_tab.laws".equals(raw)) {
            LawsGuiActionDispatcher.handle("open_tab.laws", null);
            return;
        }

        if (raw.startsWith("laws.open_list.")) {
            String idxOrSlot = raw.substring("laws.open_list.".length());
            LawsGuiActionDispatcher.handle("laws.open_list", idxOrSlot);
            return;
        }

        if (raw.startsWith("laws_list.")) {
            LawsListGuiActionDispatcher.handle(raw, null);
            return;
        }

        LawsGuiActionDispatcher.handle(raw, null);
    }

    private static boolean isAdvisorsAction(String s) {
        return s.equals("advisor_button")
                || s.equals("open_tab.advisors")
                || s.startsWith("advisors.slot.")
                || s.startsWith("advisors.pick.")
                || s.startsWith("advisors.choose_ministry.")
                || s.startsWith("advisors.");
    }

    private static String findAdvisorsBest(List<String> actions) {

        String a = findExact(actions, "advisor_button", "open_tab.advisors");
        if (a != null) return a;

        a = findPrefix(actions, "advisors.slot.");
        if (a != null) return a;

        a = findPrefix(actions, "advisors.pick.");
        if (a != null) return a;

        a = findPrefix(actions, "advisors.choose_ministry.");
        if (a != null) return a;

        return findPrefix(actions, "advisors.");
    }

    private static void dispatchAdvisors(String raw) {
        if ("advisor_button".equals(raw) || "open_tab.advisors".equals(raw)) {
            AdvisorGuiActionDispatcher.handle("open_slots", null);
            return;
        }

        if (raw.startsWith("advisors.slot.")) {
            String rc = raw.substring("advisors.slot.".length());
            AdvisorGuiActionDispatcher.handle("slot_rowcol", rc);
            return;
        }

        if (raw.startsWith("advisors.pick.")) {
            String idx = raw.substring("advisors.pick.".length());
            AdvisorGuiActionDispatcher.handle("pick", idx);
            return;
        }

        if (raw.startsWith("advisors.choose_ministry.")) {
            String m = raw.substring("advisors.choose_ministry.".length());
            AdvisorGuiActionDispatcher.handle("choose_ministry", m);
            return;
        }

        if (raw.startsWith("advisors.")) {
            String payload = raw.substring("advisors.".length());
            String action = firstToken(payload);
            String arg = remainderAfterFirstToken(payload);
            AdvisorGuiActionDispatcher.handle(action, arg);
        }
    }

    private static boolean isCoalitionAction(String s) {
        return s.equals("coalition.popup.open")
                || s.equals("coalition.invite_popup.open")
                || s.equals("coalition.clear")
                || s.startsWith("coalition.form.")
                || s.startsWith("coalition.invite.");
    }

    private static String findCoalitionBest(List<String> actions) {
        String a = findExact(actions,
                "coalition.popup.open",
                "coalition.invite_popup.open",
                "coalition.clear");
        if (a != null) return a;

        a = findPrefix(actions, "coalition.form.");
        if (a != null) return a;

        return findPrefix(actions, "coalition.invite.");
    }

    private static boolean isPartiesAction(String s) {
        return s.startsWith("politics.party.open.")
                || s.startsWith("parties.open.")
                || s.startsWith("party_open.");
    }

    private static String findPartiesBest(List<String> actions) {
        String a = findPrefix(actions, "politics.party.open.");
        if (a != null) return a;

        a = findPrefix(actions, "parties.open.");
        if (a != null) return a;

        return findPrefix(actions, "party_open.");
    }

    private static String findExact(List<String> actions, String... exact) {
        for (String e : exact) {
            for (String aa : actions) {
                if (e.equals(aa)) return aa;
            }
        }
        return null;
    }

    private static String findPrefix(List<String> actions, String prefix) {
        for (String aa : actions) {
            if (aa.startsWith(prefix)) return aa;
        }
        return null;
    }

    private static String firstToken(String s) {
        if (s == null) return null;
        int idx = s.indexOf('.');
        return (idx == -1) ? s : s.substring(0, idx);
    }

    private static String remainderAfterFirstToken(String s) {
        if (s == null) return null;
        int idx = s.indexOf('.');
        if (idx == -1 || idx >= s.length() - 1) return null;
        return s.substring(idx + 1);
    }
}