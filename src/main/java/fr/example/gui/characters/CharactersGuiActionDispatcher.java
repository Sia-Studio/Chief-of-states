// file: src/main/java/fr/example/gui/characters/CharactersGuiActionDispatcher.java
package fr.example.gui.characters;

import fr.example.characters.CharacterData;
import fr.example.characters.CharacterRegistry;
import fr.example.gui.GuiManager;

public final class CharactersGuiActionDispatcher {

    private CharactersGuiActionDispatcher() {}

    public static void handle(String action) {
        if (action == null || action.isBlank()) return;
        if (!action.startsWith("character.open.")) return;

        String payload = action.substring("character.open.".length()).trim();
        if (payload.isEmpty()) return;

        int lastDot = payload.lastIndexOf('.');
        if (lastDot <= 0 || lastDot >= payload.length() - 1) {
            System.out.println("[CHAR GUI] invalid action=" + action);
            return;
        }

        String countryId = payload.substring(0, lastDot).trim();
        String role = payload.substring(lastDot + 1).trim();

        if (countryId.isBlank() || role.isBlank()) {
            System.out.println("[CHAR GUI] invalid country/role action=" + action);
            return;
        }

        CharacterData c = findCharacter(countryId, role);
        CharacterGuiController.openCharacter(c, countryId, role);
        GuiManager.open("characters");
    }

    private static CharacterData findCharacter(String countryId, String role) {
        CharacterData c = CharacterRegistry.getSingleForRole(countryId, role);
        if (c != null) return c;

        if ("pm".equals(role)) {
            c = CharacterRegistry.getSingleForRole(countryId, "prime_minister");
            if (c != null) return c;

            c = CharacterRegistry.getSingleForRole(countryId, "head_of_government");
            if (c != null) return c;
        }

        return null;
    }
}