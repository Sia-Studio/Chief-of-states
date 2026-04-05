package fr.example.input;

public final class InputLogger {

    public static boolean ENABLED = true;

    public static void log(
            String source,
            String action,
            String details
    ) {
        if (!ENABLED) return;

        System.out.println(
                "[INPUT][" + source + "] "
                        + action + " " + details
        );
    }
}
