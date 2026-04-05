package fr.example.debug;

public final class DebugFlags {

    private static boolean showBounds = false;

    private DebugFlags() {}

    // =========================
    // TOGGLE
    // =========================
    public static void toggleBounds() {
        showBounds = !showBounds;
        System.out.println(
                "[DEBUG] showBounds = " + showBounds
        );
    }

    // =========================
    // GET
    // =========================
    public static boolean showBounds() {
        return showBounds;
    }
}
