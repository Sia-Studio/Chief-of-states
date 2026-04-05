package fr.example.gui.coalitions;

import fr.example.GameContext;
import fr.example.coalitions.CoalitionDef;
import fr.example.coalitions.CoalitionService;
import fr.example.game.country.CountryRuntime;
import fr.example.gui.GuiManager;
import fr.example.gui.politics.PoliticalGuiController;

import java.util.List;

public final class CoalitionGuiActionDispatcher {

    private CoalitionGuiActionDispatcher() {}

    public static void handle(String action) {
        if (action == null || action.isBlank()) return;

        CountryRuntime country = GameContext.getPlayerCountryOrNull();
        if (country == null) return;

        if ("coalition.popup.open".equals(action)) {
            openFormPopup(country);
            return;
        }

        if ("coalition.invite_popup.open".equals(action)) {
            CoalitionGuiController.fillInvitePopup();
            GuiManager.openPopup("coalition_invite_popup");
            return;
        }

        if ("coalition.clear".equals(action)) {
            CoalitionService.clearCoalition(country);
            PoliticalGuiController.update();
            return;
        }

        if (action.startsWith("coalition.form.")) {
            String coalitionId = action.substring("coalition.form.".length());

            if (CoalitionService.formCoalition(country, coalitionId)) {
                GuiManager.closeTopPopup();
                PoliticalGuiController.update();
            }
            return;
        }

        if (action.startsWith("coalition.invite.")) {
            String partyId = action.substring("coalition.invite.".length());

            if (CoalitionService.inviteParty(country, partyId)) {
                GuiManager.closeTopPopup();
                PoliticalGuiController.update();
            }
            return;
        }

        if (action.startsWith("coalition.remove.")) {
            String partyId = action.substring("coalition.remove.".length());

            if (CoalitionService.removeParty(country, partyId)) {
                PoliticalGuiController.update();
            }
        }
    }

    private static void openFormPopup(CountryRuntime country) {
        if (country == null) return;

        if (country.getActiveCoalitionId() != null && !country.getActiveCoalitionId().isBlank()) {
            return;
        }

        List<CoalitionDef> defs = CoalitionService.getAvailableCoalitions(country);

        if (defs.isEmpty()) {
            return;
        }

        if (defs.size() == 1) {
            CoalitionService.formCoalition(country, defs.get(0).getId());
            PoliticalGuiController.update();
            return;
        }

        CoalitionGuiController.fillFormPopup();
        GuiManager.openPopup("coalition_select_popup");
    }
}