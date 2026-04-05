package fr.example.decisions.gui;

public final class DecisionGuiBridge {

    private DecisionGuiBridge() {}

    public static boolean isDecisionAction(String actionId) {
        if (actionId == null) return false;

        return actionId.equals("decisions_open.decisions_categories")
                || actionId.equals("back.to.categories")
                || actionId.startsWith("close.decisions_")
                || actionId.startsWith("decision_categories.")
                || actionId.startsWith("decisions.");
    }

    public static boolean handleIfDecisionAction(String actionId) {

        if (!isDecisionAction(actionId)) return false;

        DecisionGuiActionDispatcher.handle(actionId, null);
        return true;
    }
}
