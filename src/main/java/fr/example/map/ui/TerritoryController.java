package fr.example.map.ui;

import fr.example.buildings.BuildingService;
import fr.example.gui.GuiContext;
import fr.example.map.State;

import java.util.List;

public class TerritoryController {

    private final List<State> states;
    private final String playerCountryId;
    private final BuildingService buildingService;

    private final int maxHorizontalSlot;
    private final int maxVerticalSlot;

    private boolean active = false;
    private int scrollIndex = 0;

    // =================================================
    // CONSTRUCTOR OFFICIEL
    // =================================================
    public TerritoryController(
            List<State> states,
            String playerCountryId,
            BuildingService buildingService,
            int maxHorizontalSlot,
            int maxVerticalSlot
    ) {
        this.states = states;
        this.playerCountryId = playerCountryId;
        this.buildingService = buildingService;
        this.maxHorizontalSlot = maxHorizontalSlot;
        this.maxVerticalSlot = maxVerticalSlot;
    }

    // =================================================
    // STATE
    // =================================================
    public void open() {
        active = true;
    }

    public void close() {
        active = false;
        scrollIndex = 0;
    }

    public boolean isActive() {
        return active;
    }

    // =================================================
    // SCROLL
    // =================================================
    public void scrollUp() {
        scrollIndex = Math.max(0, scrollIndex - 1);
    }

    public void scrollDown() {
        int max =
                Math.max(0, states.size() - maxVerticalSlot);
        scrollIndex = Math.min(max, scrollIndex + 1);
    }

    // =================================================
    // GUI FEED
    // =================================================
    public void renderToGui() {
        if (!active) return;

        int index = 0;

        for (int i = scrollIndex;
             i < states.size() && index < maxVerticalSlot;
             i++) {

            State state = states.get(i);

            if (state == null) continue;
            if (state.getOwner() == null) continue;

            if (!state.getOwner().equals(playerCountryId)) {
                continue;
            }

            GuiContext.set(
                    "state_" + index + "_id",
                    state.getId()
            );

            GuiContext.set(
                    "state_" + index + "_population",
                    String.valueOf(state.getPopulation())
            );

            // ✅ BuildingService prend maintenant une Map<String,Long>
            GuiContext.set(
                    "state_" + index + "_buildings",
                    buildingService.getBuildingsAsText(state.getBuildings())
            );

            index++;
        }
    }
}
