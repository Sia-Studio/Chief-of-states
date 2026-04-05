package fr.example;

public final class GameStateManager {

    private static GameState current =
            GameState.COUNTRY_SELECTION;

    private GameStateManager() {}

    public static void set(GameState state) {
        if (state == null) return;

        if (current != state) {
            current = state;
            System.out.println("[GAME STATE] -> " + state);
        }
    }

    public static GameState get() {
        return current;
    }

    public static boolean is(GameState state) {
        return current == state;
    }
}
