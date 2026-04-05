// file: src/main/java/fr/example/gui/territories/TerritoriesGuiController.java
package fr.example.gui.territories;

import fr.example.gui.GuiContext;
import fr.example.territories.TerritorySelection;

/**
 * TerritoriesGuiController — COS WM
 *
 * - injecte les bindings GUI (sel.count, etc.)
 * - gère un mode "merge armé" déclenché via bouton GUI
 *   => ensuite clic droit sur un état cible (carte)
 */
public final class TerritoriesGuiController {

    private TerritoriesGuiController() {}

    private static volatile int scrollIndex = 0;

    /** true = on attend un clic droit sur un état cible */
    private static volatile boolean mergeArmed = false;

    public static void onOpen() {
        mergeArmed = false;
        update();
    }

    public static void update() {

        // compteur sélection
        GuiContext.set("territories.sel.count", String.valueOf(TerritorySelection.count()));

        // état du mode merge
        GuiContext.set("territories.merge.armed", mergeArmed ? "yes" : "no");

        // petit help (tu peux l’utiliser dans la GUI si tu veux)
        String help = mergeArmed
                ? "MODE FUSION : clic droit sur un état cible"
                : "Sélection : LSHIFT + clic gauche (bleu clair)";
        GuiContext.set("territories.merge.help", help);

        // TODO (si tu as une liste scrollée d'états) :
        // inject @territories.state_0.*, state_1.*, state_2.* selon scrollIndex
        // Ici je ne touche pas ton flow existant.
    }

    public static void scrollUp() {
        scrollIndex = Math.max(0, scrollIndex - 1);
        update();
    }

    public static void scrollDown() {
        scrollIndex = scrollIndex + 1;
        update();
    }

    public static void clearSelection() {
        TerritorySelection.clear();
        mergeArmed = false;
        update();
    }

    public static void armMergeMode() {
        // on arme uniquement si on a une sélection
        if (TerritorySelection.count() <= 0) {
            mergeArmed = false;
        } else {
            mergeArmed = true;
        }
        update();
    }

    public static void disarmMergeMode() {
        mergeArmed = false;
        update();
    }

    public static boolean isMergeArmed() {
        return mergeArmed;
    }

    /** Appelé après merge réussi */
    public static void onMergeDone() {
        mergeArmed = false;
        update();
    }
}
