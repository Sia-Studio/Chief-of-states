package fr.example.characters;

public class CharacterPanel {

    private final CharacterData character;
    private final String role;

    public CharacterPanel(CharacterData character, String role) {
        this.character = character;
        this.role = role;
    }

    // =========================
    // DATA
    // =========================

    public CharacterData getCharacter() {
        return character;
    }

    /**
     * ✅ UTILISÉ PAR LE GUI
     */
    public String getRole() {
        return role;
    }

    public boolean isGeneric() {
        return character != null && character.isGeneric();
    }

    // =========================
    // FUTUR HUD
    // =========================

    /**
     * HUD legacy (OpenGL futur)
     */
    public void render(float x, float y) {
        // futur rendu HUD
    }
}