// file: src/main/java/fr/example/diplomacy/DiplomacyGuiActionDispatcher.java
package fr.example.diplomacy;

import fr.example.gui.GuiContext;

import java.util.Set;

/**
 * Dispatcher GUI Diplomatie.
 *
 * COMPATIBILITÉ :
 * - update() : legacy (frame-based) -> consomme les clics via GuiContext.consumeClickedButtons()
 * - handle(id) : modèle centralisé (appelé par GAD), ne consomme jamais l'input
 *
 * NOTE :
 * - Si tu passes full-GAD, tu peux arrêter d'appeler update() depuis UiActionControllers
 *   pour éviter une "double conso" des clics.
 */
public final class DiplomacyGuiActionDispatcher {

    private DiplomacyGuiActionDispatcher() {}

    // =================================================
    // LEGACY API (CONSERVÉE)
    // =================================================
    public static void update() {

        Set<String> clicked = GuiContext.consumeClickedButtons();
        if (clicked == null || clicked.isEmpty()) return;

        // legacy: on traite tout (mais si tu veux 1 action/frame => le GAD s'en charge)
        for (String id : clicked) {
            handle(id);
        }
    }

    // =================================================
    // NOUVELLE API (RÉFÉRENCE)
    // =================================================
    public static void handle(String id) {

        if (id == null) return;
        id = id.trim();
        if (!id.startsWith("diplo.")) return;

        // diplo.xxx[.arg]
        String payload = id.substring("diplo.".length());
        String action = firstToken(payload);
        String arg = remainderAfterFirstToken(payload);

        String target = GuiContext.get("diplo_target_country");
        if (target == null || target.isBlank()) {
            System.out.println("[DIPLO][GAD] ignore: no diplo_target_country for " + id);
            return;
        }

        switch (action) {

            case "declare_war" ->
                    DiplomacyActionHandler.declareWar(target);

            case "propose_alliance" ->
                    DiplomacyActionHandler.proposeAlliance(target);

            case "sign_trade" ->
                    DiplomacyActionHandler.signTrade(target);

            // optionnel si tu as des boutons "diplo.select_target.RUA"
            case "select_target" -> {
                if (arg == null || arg.isBlank()) {
                    System.out.println("[DIPLO][GAD] select_target missing arg: " + id);
                    return;
                }
                String t = arg.trim();
                GuiContext.set("diplo_target_country", t);
                System.out.println("[DIPLO][GAD] target=" + t);
            }

            default -> System.out.println("[DIPLO][GAD] unknown action=" + id);
        }
    }

    // =================================================
    // HELPERS
    // =================================================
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
