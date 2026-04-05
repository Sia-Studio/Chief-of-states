package fr.example.map.mappanelgroup;

import static org.lwjgl.opengl.GL11.*;

public final class MapRenderSystem {

    public void renderMap(
            int textureId,
            int mapW,
            int mapH,
            MapCamera camera
    ) {
        glEnable(GL_TEXTURE_2D);
        glBindTexture(GL_TEXTURE_2D, textureId);

        glPushMatrix();
        glScalef(camera.getZoom(), camera.getZoom(), 1f);
        glTranslatef(-camera.getCamX(), -camera.getCamY(), 0f);

        glBegin(GL_QUADS);
        glTexCoord2f(0, 0); glVertex2f(0, 0);
        glTexCoord2f(1, 0); glVertex2f(mapW, 0);
        glTexCoord2f(1, 1); glVertex2f(mapW, mapH);
        glTexCoord2f(0, 1); glVertex2f(0, mapH);
        glEnd();

        glPopMatrix();
    }
}
