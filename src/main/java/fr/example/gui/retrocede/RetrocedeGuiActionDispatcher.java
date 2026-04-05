package fr.example.gui.retrocede;

import fr.example.effects.state.RetrocedeEffect;
import fr.example.gui.GuiManager;
import fr.example.gui.GuiOverlayManager;
import fr.example.map.State;
import fr.example.map.ui.StateInfoController;

public final class RetrocedeGuiActionDispatcher {

    private static final String PREFIX_OPEN = "retrocede.open";
    private static final String PREFIX_TO   = "retrocede.to.";

    private RetrocedeGuiActionDispatcher() {}

    public static void handle(String raw) {

        if (raw == null || raw.isBlank()) return;

        // OPEN
        if (PREFIX_OPEN.equals(raw)) {
            State state = StateInfoController.getLastState();
            GuiManager.openTab("retrocede");
            RetrocedeGuiController.onOpen(state);
            return;
        }

        // GIVE TO
        if (raw.startsWith(PREFIX_TO)) {
            String target = raw.substring(PREFIX_TO.length()).trim();
            State state = StateInfoController.getLastState();
            if (state == null) return;

            new RetrocedeEffect(target).applyToStateDirect(state);

            // refresh overlay data (owner line etc.)
            StateInfoController.update(state);

            // ✅ ferme le tab retrocede après action
            GuiOverlayManager.closeTab();
        }
    }
}
