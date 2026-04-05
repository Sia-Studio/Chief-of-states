// file: src/main/java/fr/example/army/ui/ArmyWindow.java
package fr.example.army.ui;

import fr.example.army.Brigade;
import fr.example.army.Division;
import fr.example.ui.TextRenderer;

import java.util.List;

public class ArmyWindow {

    public enum Tab {
        OVERVIEW,
        DIVISIONS,
        STATS
    }

    private boolean visible = false;
    private Tab activeTab = Tab.OVERVIEW;

    private final List<Division> divisions;
    private Division selectedDivision;

    public ArmyWindow(List<Division> divisions) {
        this.divisions = divisions;
    }

    public void toggle() { visible = !visible; }
    public void show() { visible = true; }
    public void hide() { visible = false; }
    public boolean isVisible() { return visible; }

    public void setTab(Tab tab) {
        if (tab != null) activeTab = tab;
    }

    public void setSelectedDivision(Division division) {
        this.selectedDivision = division;
    }

    public void render() {

        if (!visible) return;

        float x = 50f;
        float y = 620f;

        TextRenderer.drawText("ARMY", x, y);
        y -= 25;

        TextRenderer.drawText("[1] Overview  [2] Divisions  [3] Stats", x, y);
        y -= 30;

        switch (activeTab) {
            case OVERVIEW -> renderOverview(x, y);
            case DIVISIONS -> renderDivisions(x, y);
            case STATS -> renderStats(x, y);
        }
    }

    private void renderOverview(float x, float y) {
        int selectedCount = 0;
        for (Division d : divisions) {
            if (d != null && d.isSelected()) selectedCount++;
        }

        TextRenderer.drawText("Total divisions: " + divisions.size(), x, y);
        y -= 18;
        TextRenderer.drawText("Selected: " + selectedCount, x, y);
    }

    private void renderDivisions(float x, float y) {

        for (Division d : divisions) {

            boolean selected = d == selectedDivision || d.isSelected();

            TextRenderer.drawText(
                    (selected ? "> " : "  ")
                            + d.getId()
                            + " (Canton "
                            + d.getCurrentCanton()
                            + ")",
                    x,
                    y
            );

            y -= 18;
        }
    }

    private void renderStats(float x, float y) {

        if (selectedDivision == null) {
            TextRenderer.drawText("No division selected", x, y);
            return;
        }

        TextRenderer.drawText("Division: " + selectedDivision.getId(), x, y);
        y -= 20;

        for (Brigade b : selectedDivision.getBrigades()) {

            TextRenderer.drawText(
                    "- "
                            + b.getType()
                            + " : "
                            + b.getManpower()
                            + "/" + b.getManpowerMax()
                            + " (" + b.getStrengthPercent() + "%)"
                            + " (CP " + b.getCombatPower() + ")",
                    x,
                    y
            );
            y -= 16;
        }
    }
}