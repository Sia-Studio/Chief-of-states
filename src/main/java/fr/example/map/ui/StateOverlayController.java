package fr.example.map.ui;

import fr.example.gui.GuiContext;
import fr.example.gui.GuiManager;

public final class StateOverlayController {

    private StateOverlayController() {}

    public static void update() {

        // ✅ 1) déclenchement "virtuel" (MapPanel / MapClickSystem)
        boolean triggeredByVirtualButton =
                GuiContext.isButtonClicked("open.state_info_overlay");

        // ✅ 2) déclenchement string (safe) : MapPanel peut faire GuiContext.set(...)
        boolean triggeredByFlag =
                "true".equalsIgnoreCase(GuiContext.get("open.state_info_overlay"));

        if (!triggeredByVirtualButton && !triggeredByFlag) {
            return;
        }

        // reset flag si utilisé
        if (triggeredByFlag) {
            GuiContext.set("open.state_info_overlay", "false");
        }

        // (optionnel) état déjà sélectionné
        String stateId = GuiContext.get("state_overlay_state");
        if (stateId != null) {
            GuiContext.set("selected_state_id", stateId);
        }

        GuiManager.open("state_info_overlay");
    }
}
