package fr.example.army.ui;

import fr.example.army.Division;
import org.lwjgl.opengl.GL11;

import java.util.List;
import java.util.Map;

public class DivisionPathRenderer {

    private final List<Division> divisions;
    private final Map<Integer, float[]> cantonCenters;

    public DivisionPathRenderer(
            List<Division> divisions,
            Map<Integer, float[]> cantonCenters
    ) {
        this.divisions = divisions;
        this.cantonCenters = cantonCenters;
    }

    public void render() {

        if (divisions == null || cantonCenters == null) return;

        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glColor3f(1f, 1f, 0f);

        for (Division d : divisions) {

            List<Integer> path = d.getCurrentPath();
            if (path == null || path.size() < 2) continue;

            GL11.glBegin(GL11.GL_LINE_STRIP);

            for (int cantonId : path) {
                float[] pos = cantonCenters.get(cantonId);
                if (pos != null) {
                    GL11.glVertex2f(pos[0], pos[1]);
                }
            }

            GL11.glEnd();
        }

        GL11.glColor3f(1f, 1f, 1f);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
    }
}
