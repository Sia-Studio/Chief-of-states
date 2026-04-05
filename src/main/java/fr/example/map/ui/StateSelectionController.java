package fr.example.map.ui;

import fr.example.buildings.BuildingService;
import fr.example.gui.GuiContext;
import fr.example.map.State;
import fr.example.map.cantons.CantonDistributionService;

import java.util.Map;

public class StateSelectionController {

    private final BuildingService buildingService;

    public StateSelectionController(BuildingService buildingService) {
        this.buildingService = buildingService;
    }

    public void onStateSelected(State state) {

        if (state == null) return;

        // =========================
        // IDENTITÉ ÉTAT
        // =========================
        GuiContext.set("state_id", state.getId());

        // =========================
        // DÉMOGRAPHIE (reste au niveau state)
        // =========================
        GuiContext.set("population", String.valueOf(state.getPopulation()));
        GuiContext.set("manpower", String.valueOf(state.getManpower()));

        // =========================
        // ✅ RESSOURCES / BÂTIMENTS : AGRÉGÉS SUR LES CANTONS DU STATE
        // =========================
        Map<String, Long> res =
                CantonDistributionService.aggregateResourcesForState(state);

        Map<String, Long> bld =
                CantonDistributionService.aggregateBuildingsForState(state);

        // =========================
        // RESSOURCES (tu gardes tes clés GUI existantes)
        // =========================
        GuiContext.set("coal",  String.valueOf(res.getOrDefault("coal", 0L)));
        GuiContext.set("steel", String.valueOf(res.getOrDefault("steel", 0L)));
        GuiContext.set("oil",   String.valueOf(res.getOrDefault("oil", 0L)));

        // =========================
        // BÂTIMENTS (mêmes clés GUI)
        // =========================
        GuiContext.set("steel_mill", String.valueOf(bld.getOrDefault("steel_mill", 0L)));
        GuiContext.set("barracks",   String.valueOf(bld.getOrDefault("barracks", 0L)));

        // =========================
        // MANQUANTS (TEXTE) : version Map (cantons)
        // =========================
        GuiContext.set(
                "missing_buildings",
                buildingService.getMissingAsText(bld)
        );
    }
}
