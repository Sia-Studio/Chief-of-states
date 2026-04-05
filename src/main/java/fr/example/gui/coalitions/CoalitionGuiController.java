// file: src/main/java/fr/example/gui/coalitions/CoalitionGuiController.java
package fr.example.gui.coalitions;

import fr.example.GameContext;
import fr.example.coalitions.CoalitionDef;
import fr.example.coalitions.CoalitionService;
import fr.example.game.country.CountryRuntime;
import fr.example.gui.GuiContext;
import fr.example.parties.Party;
import fr.example.parties.PartyRegistry;

import java.util.List;

public final class CoalitionGuiController {

    private CoalitionGuiController() {}

    public static void fillFormPopup() {
        CountryRuntime country = GameContext.getPlayerCountryOrNull();
        if (country == null) return;

        GuiContext.clearPrefix("coalition.formable.");

        List<CoalitionDef> defs = CoalitionService.getAvailableCoalitions(country);

        int i = 0;
        for (CoalitionDef def : defs) {
            String p = "coalition.formable." + i;

            GuiContext.set(p + ".id", def.getId());
            GuiContext.set(p + ".name", def.getId());
            GuiContext.set(p + ".action", "coalition.form." + def.getId());

            i++;
        }

        GuiContext.set("coalition.formable.count", String.valueOf(i));
    }

    public static void fillInvitePopup() {
        CountryRuntime country = GameContext.getPlayerCountryOrNull();
        if (country == null) return;

        GuiContext.clearPrefix("coalition.invitable.");

        List<String> ids = CoalitionService.getInvitablePartyIds(country);

        int i = 0;
        for (String partyId : ids) {
            Party pty = PartyRegistry.get(partyId);
            String p = "coalition.invitable." + i;

            GuiContext.set(p + ".id", partyId);
            GuiContext.set(p + ".name", partyId);
            GuiContext.set(p + ".action", "coalition.invite." + partyId);

            if (pty != null && pty.getIcon() != null && !pty.getIcon().isBlank()) {
                GuiContext.set(p + ".icon", pty.getIcon());
            }

            i++;
        }

        GuiContext.set("coalition.invitable.count", String.valueOf(i));
    }
}