// file: src/main/java/fr/example/map/country/selection/CountrySelectionController.java
package fr.example.map.country.selection;

import com.fasterxml.jackson.databind.JsonNode;
import fr.example.GameContext;
import fr.example.game.World;
import fr.example.game.country.CountryRuntime;
import fr.example.ideology.Ideology;
import fr.example.ideology.IdeologyService;
import fr.example.json.CountryJsonLoader;
import fr.example.map.MapPanel;
import fr.example.map.country.CountryData;
import fr.example.title.TitleRuntimeService;

import java.util.List;
import java.util.Map;

/**
 * Contrôleur de sélection du pays joueur.
 *
 * RÈGLES COS-WM :
 * - La sélection est GUI-only
 * - Le CountryRuntime est créé UNE SEULE FOIS
 * - Le JSON source est injecté AU MOMENT DE LA CRÉATION
 */
public final class CountrySelectionController {

    private static CountryData selected;
    private static boolean active;

    private CountrySelectionController() {}

    // =================================================
    // START
    // =================================================
    public static void start(
            List<CountryData> countries,
            MapPanel mapPanel
    ) {
        selected = null;
        active = true;

        GuiCountrySelectionController.clear();

        System.out.println("[COUNTRY] Selection mode started");
    }

    // =================================================
    // SELECT
    // =================================================
    public static void select(CountryData country) {

        if (!active || country == null) return;
        if (selected == country) return;

        selected = country;

        System.out.println(
                "[COUNTRY] Selected " + country.getId()
        );

        GuiCountrySelectionController.update(country);
    }

    // =================================================
    // CONFIRM
    // =================================================
    public static void confirm() {

        if (!active || selected == null) {
            System.out.println("[COUNTRY] confirm ignored");
            return;
        }

        // 🔒 verrou immédiat
        active = false;

        World world = GameContext.getWorld();

        CountryRuntime runtime =
                world.getCountry(selected.getId());

        if (runtime == null) {

            Ideology ideology =
                    new IdeologyService().getDefaultIdeology();

            if (ideology == null) {
                throw new IllegalStateException(
                        "No ideology available for " + selected.getId()
                );
            }

            // 🔥 JSON SOURCE — OBLIGATOIRE POUR CRI
            JsonNode countryJson =
                    CountryJsonLoader.load(selected.getId());

            runtime = new CountryRuntime(
                    selected,
                    ideology,
                    countryJson
            );

            // =================================================
            // ✅ SEED LEGACY TITLE (compat country JSON "title")
            // =================================================
            TitleRuntimeService.seedLegacyStartingTitle(runtime);

            // =================================================
            // ✅ INJECTER LES LOIS DE DÉPART DANS LE RUNTIME
            // =================================================
            Map<String, String> startingLaws = selected.getStartingLaws();
            if (startingLaws != null && !startingLaws.isEmpty()) {
                for (Map.Entry<String, String> e : startingLaws.entrySet()) {
                    if (e == null) continue;

                    String slotId = e.getKey();
                    String lawId = e.getValue();

                    if (slotId == null || slotId.isBlank()) continue;
                    if (lawId == null || lawId.isBlank()) continue;

                    runtime.setActiveLawId(slotId.trim(), lawId.trim());
                }
            }

            System.out.println(
                    "[COUNTRY] Runtime created id=" + runtime.getId()
                            + " startingLaws=" + selected.getStartingLaws()
                            + " activeLaws=" + runtime.getActiveLawIds()
                            + " activeTitles=" + runtime.getActiveTitleIdsInAddOrder()
            );

            world.addCountry(runtime);
        }

        GameContext.setPlayerCountry(runtime);

        System.out.println(
                "[COUNTRY] Player country = " + runtime.getId()
        );
    }

    // =================================================
    // GETTERS
    // =================================================
    public static boolean isActive() {
        return active;
    }

    public static CountryData getSelected() {
        return selected;
    }

    public static boolean hasSelectedCountry() {
        return selected != null;
    }
}