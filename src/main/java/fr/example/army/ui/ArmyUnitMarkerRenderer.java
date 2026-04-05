// file: src/main/java/fr/example/army/ui/ArmyUnitMarkerRenderer.java
package fr.example.army.ui;

import fr.example.army.Brigade;
import fr.example.army.BrigadeType;
import fr.example.army.Division;
import org.lwjgl.opengl.GL11;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.File;
import java.util.*;

import static org.lwjgl.opengl.GL11.*;

public final class ArmyUnitMarkerRenderer {

    // =========================
    // TEXTURES
    // =========================
    private static final String TEX_INF = "resources_ldn/textures/army/unit_inf.png";
    private static final String TEX_ART = "resources_ldn/textures/army/unit_art.png";
    private static final String TEX_TNK = "resources_ldn/textures/army/unit_tnk.png";
    private static final String TEX_GEN = "resources_ldn/textures/army/unit_generic.png";

    private int texInf = 0;
    private int texArt = 0;
    private int texTnk = 0;
    private int texGen = 0;

    private boolean loaded = false;

    // =========================
    // CONFIG
    // =========================
    private int iconSizePx = 18;
    private int stackOffsetPx = 16;

    private int framePadPx = 3;
    private float frameAlpha = 0.95f;
    private float glowAlpha  = 0.35f;

    private float goldR = 1.00f;
    private float goldG = 0.84f;
    private float goldB = 0.00f;

    private float moveArrowAlpha = 0.80f;
    private float moveArrowWidth = 2.5f;
    private int moveArrowHeadSizePx = 10;

    public void setIconSizePx(int px) { this.iconSizePx = Math.max(8, px); }
    public void setStackOffsetPx(int px) { this.stackOffsetPx = Math.max(6, px); }

    public void setFramePadPx(int px) { this.framePadPx = Math.max(0, px); }

    public void setMoveArrowAlpha(float a) { this.moveArrowAlpha = Math.max(0f, Math.min(1f, a)); }
    public void setMoveArrowWidth(float w) { this.moveArrowWidth = Math.max(1f, w); }
    public void setMoveArrowHeadSizePx(int px) { this.moveArrowHeadSizePx = Math.max(6, px); }

    public void ensureLoaded() {
        if (loaded) return;

        texInf = tryLoadTexture(TEX_INF);
        texArt = tryLoadTexture(TEX_ART);
        texTnk = tryLoadTexture(TEX_TNK);
        texGen = tryLoadTexture(TEX_GEN);

        if (texGen == 0) {
            texGen = (texInf != 0 ? texInf : (texArt != 0 ? texArt : texTnk));
        }

        loaded = true;
        System.out.println("[ARMY][MARKERS] loaded textures inf=" + texInf + " art=" + texArt + " tnk=" + texTnk + " gen=" + texGen);
    }

    // =================================================
    // ✅ MULTI-SELECTION RENDER
    // - selectedDivisionIds = toutes les divisions sélectionnées
    // - primarySelectedDivisionId = division principale (flèche de move)
    // =================================================
    public void render(
            List<Division> divisions,
            Map<Integer, int[]> cantonCenters,
            float camX, float camY, float zoom,
            Set<String> selectedDivisionIds,
            String primarySelectedDivisionId
    ) {
        if (divisions == null || divisions.isEmpty()) return;
        if (cantonCenters == null || cantonCenters.isEmpty()) return;
        if (zoom <= 0f) return;

        ensureLoaded();
        if (texGen == 0) return;

        Set<String> selectedIds = (selectedDivisionIds == null)
                ? Collections.emptySet()
                : selectedDivisionIds;

        Map<Integer, List<Integer>> byCanton = new HashMap<>();
        for (int i = 0; i < divisions.size(); i++) {
            Division d = divisions.get(i);
            if (d == null) continue;
            int c = d.getCurrentCanton();
            if (c <= 0) continue;
            byCanton.computeIfAbsent(c, k -> new ArrayList<>()).add(i);
        }

        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glEnable(GL11.GL_TEXTURE_2D);

        GL11.glColor4f(1f, 1f, 1f, 1f);

        for (var e : byCanton.entrySet()) {
            int cantonId = e.getKey();
            int[] center = cantonCenters.get(cantonId);
            if (center == null) continue;

            float baseSX = (center[0] - camX) * zoom;
            float baseSY = (center[1] - camY) * zoom;

            List<Integer> idxs = e.getValue();
            if (idxs == null || idxs.isEmpty()) continue;

            for (int k = 0; k < idxs.size(); k++) {
                int idx = idxs.get(k);
                if (idx < 0 || idx >= divisions.size()) continue;

                Division d = divisions.get(idx);
                if (d == null) continue;

                boolean selected = isSelected(d, selectedIds);
                int tex = pickTexture(d);

                int x = Math.round(baseSX);
                int y = Math.round(baseSY - k * stackOffsetPx);

                if (selected) {
                    GL11.glColor4f(1f, 1f, 1f, 1f);
                } else {
                    GL11.glColor4f(1f, 1f, 1f, 0.85f);
                }

                drawIcon(tex, x, y, iconSizePx);

                if (selected) {
                    glDisable(GL_TEXTURE_2D);
                    drawSelectionBrackets(x, y, iconSizePx, framePadPx);
                    glEnable(GL_TEXTURE_2D);

                    GL11.glColor4f(1f, 1f, 1f, 1f);
                }
            }
        }

        if (primarySelectedDivisionId != null && !primarySelectedDivisionId.isBlank()) {
            Division primary = findDivisionById(divisions, primarySelectedDivisionId);
            if (primary != null && primary.isMoving()) {
                drawMovementArrow(primary, cantonCenters, camX, camY, zoom);
            }
        }

        GL11.glColor4f(1f, 1f, 1f, 1f);
        GL11.glDisable(GL11.GL_BLEND);
    }

    public int findDivisionIndexAt(
            double mouseX, double mouseY,
            List<Division> divisions,
            Map<Integer, int[]> cantonCenters,
            float camX, float camY, float zoom
    ) {
        if (divisions == null || divisions.isEmpty()) return -1;
        if (cantonCenters == null || cantonCenters.isEmpty()) return -1;
        if (zoom <= 0f) return -1;

        Map<Integer, List<Integer>> byCanton = new HashMap<>();
        for (int i = 0; i < divisions.size(); i++) {
            Division d = divisions.get(i);
            if (d == null) continue;
            int c = d.getCurrentCanton();
            if (c <= 0) continue;
            byCanton.computeIfAbsent(c, k -> new ArrayList<>()).add(i);
        }

        int half = iconSizePx / 2;

        for (var e : byCanton.entrySet()) {
            int cantonId = e.getKey();
            int[] center = cantonCenters.get(cantonId);
            if (center == null) continue;

            float baseSX = (center[0] - camX) * zoom;
            float baseSY = (center[1] - camY) * zoom;

            List<Integer> idxs = e.getValue();
            if (idxs == null || idxs.isEmpty()) continue;

            for (int kk = idxs.size() - 1; kk >= 0; kk--) {
                int idx = idxs.get(kk);
                int x = Math.round(baseSX);
                int y = Math.round(baseSY - kk * stackOffsetPx);

                int left = x - half;
                int right = x + half;
                int top = y - half;
                int bottom = y + half;

                if (mouseX >= left && mouseX <= right && mouseY >= top && mouseY <= bottom) {
                    return idx;
                }
            }
        }

        return -1;
    }

    private boolean isSelected(Division d, Set<String> selectedIds) {
        return d != null
                && d.getId() != null
                && selectedIds.contains(d.getId());
    }

    private Division findDivisionById(List<Division> divisions, String id) {
        if (divisions == null || id == null) return null;
        for (Division d : divisions) {
            if (d != null && id.equals(d.getId())) return d;
        }
        return null;
    }

    private int pickTexture(Division d) {
        BrigadeType dom = dominantType(d);
        if (dom == null) return texGen;

        return switch (dom) {
            case INFANTRY, MOTORIZED_INFANTRY, CAVALRY -> (texInf != 0 ? texInf : texGen);
            case ARTILLERY -> (texArt != 0 ? texArt : texGen);
            case TANK -> (texTnk != 0 ? texTnk : texGen);
            case HELICOPTER -> (texTnk != 0 ? texTnk : texGen);
        };
    }

    private BrigadeType dominantType(Division d) {
        List<Brigade> bs = (d == null ? null : d.getBrigades());
        if (bs == null || bs.isEmpty()) return null;

        long best = -1;
        BrigadeType bestType = null;

        for (Brigade b : bs) {
            if (b == null || b.getType() == null) continue;
            long mp = Math.max(0, (long) b.getManpower());
            if (mp > best) {
                best = mp;
                bestType = b.getType();
            }
        }
        return bestType;
    }

    private void drawIcon(int tex, int cx, int cy, int size) {
        if (tex == 0) return;

        int half = size / 2;
        float x0 = cx - half;
        float y0 = cy - half;
        float x1 = cx + half;
        float y1 = cy + half;

        glBindTexture(GL_TEXTURE_2D, tex);
        glBegin(GL_QUADS);
        glTexCoord2f(0f, 0f); glVertex2f(x0, y0);
        glTexCoord2f(1f, 0f); glVertex2f(x1, y0);
        glTexCoord2f(1f, 1f); glVertex2f(x1, y1);
        glTexCoord2f(0f, 1f); glVertex2f(x0, y1);
        glEnd();
    }

    private void drawSelectionBrackets(int cx, int cy, int size, int pad) {

        int half = size / 2;

        float x0 = (cx - half) - pad;
        float y0 = (cy - half) - pad;
        float x1 = (cx + half) + pad;
        float y1 = (cy + half) + pad;

        x0 = Math.round(x0);
        y0 = Math.round(y0);
        x1 = Math.round(x1);
        y1 = Math.round(y1);

        float corner = Math.max(5f, Math.min(10f, (size + pad * 2) * 0.35f));

        glColor4f(goldR, goldG, goldB, glowAlpha);
        glLineWidth(5f);
        drawBracketLines(x0, y0, x1, y1, corner);

        glColor4f(goldR, goldG, goldB, frameAlpha);
        glLineWidth(2f);
        drawBracketLines(x0, y0, x1, y1, corner);

        glLineWidth(1f);
        glColor4f(1f, 1f, 1f, 1f);
    }

    private void drawBracketLines(float x0, float y0, float x1, float y1, float c) {

        glBegin(GL_LINES);

        glVertex2f(x0, y0);     glVertex2f(x0 + c, y0);
        glVertex2f(x0, y0);     glVertex2f(x0, y0 + c);

        glVertex2f(x1, y0);     glVertex2f(x1 - c, y0);
        glVertex2f(x1, y0);     glVertex2f(x1, y0 + c);

        glVertex2f(x0, y1);     glVertex2f(x0 + c, y1);
        glVertex2f(x0, y1);     glVertex2f(x0, y1 - c);

        glVertex2f(x1, y1);     glVertex2f(x1 - c, y1);
        glVertex2f(x1, y1);     glVertex2f(x1, y1 - c);

        glEnd();
    }

    private void drawMovementArrow(
            Division d,
            Map<Integer, int[]> cantonCenters,
            float camX, float camY, float zoom
    ) {
        if (d == null) return;

        List<Integer> path = d.getCurrentPath();
        if (path == null || path.size() < 2) return;

        int startIdx = Math.max(0, Math.min(d.getPathIndex(), path.size() - 1));
        if (startIdx >= path.size() - 1) return;

        List<float[]> pts = new ArrayList<>();
        for (int i = startIdx; i < path.size(); i++) {
            Integer cid = path.get(i);
            if (cid == null) continue;
            int[] c = cantonCenters.get(cid);
            if (c == null) continue;

            float sx = (c[0] - camX) * zoom;
            float sy = (c[1] - camY) * zoom;
            pts.add(new float[]{Math.round(sx), Math.round(sy)});
        }

        if (pts.size() < 2) return;

        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        glColor4f(goldR, goldG, goldB, Math.max(0f, moveArrowAlpha * 0.35f));
        glLineWidth(Math.max(1f, moveArrowWidth + 2f));
        glBegin(GL_LINE_STRIP);
        for (float[] p : pts) glVertex2f(p[0], p[1]);
        glEnd();

        glColor4f(goldR, goldG, goldB, moveArrowAlpha);
        glLineWidth(moveArrowWidth);
        glBegin(GL_LINE_STRIP);
        for (float[] p : pts) glVertex2f(p[0], p[1]);
        glEnd();

        float[] p0 = pts.get(pts.size() - 2);
        float[] p1 = pts.get(pts.size() - 1);

        glColor4f(goldR, goldG, goldB, Math.max(0f, moveArrowAlpha * 0.35f));
        drawArrowHead(p0[0], p0[1], p1[0], p1[1], moveArrowHeadSizePx + 4);

        glColor4f(goldR, goldG, goldB, moveArrowAlpha);
        drawArrowHead(p0[0], p0[1], p1[0], p1[1], moveArrowHeadSizePx);

        glLineWidth(1f);
        glColor4f(1f, 1f, 1f, 1f);
        glDisable(GL_BLEND);
        glEnable(GL_TEXTURE_2D);
    }

    private void drawArrowHead(float x0, float y0, float x1, float y1, int sizePx) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.001f) return;

        float ux = dx / len;
        float uy = dy / len;

        float px = -uy;
        float py =  ux;

        float headLen = Math.max(6f, sizePx);
        float halfW   = Math.max(3f, sizePx * 0.45f);

        float bx = x1 - ux * headLen;
        float by = y1 - uy * headLen;

        float lx = bx + px * halfW;
        float ly = by + py * halfW;

        float rx = bx - px * halfW;
        float ry = by - py * halfW;

        glBegin(GL_TRIANGLES);
        glVertex2f(Math.round(x1), Math.round(y1));
        glVertex2f(Math.round(lx), Math.round(ly));
        glVertex2f(Math.round(rx), Math.round(ry));
        glEnd();
    }

    private int tryLoadTexture(String path) {
        try {
            File f = new File(path);
            if (!f.exists()) {
                System.out.println("[ARMY][MARKERS] missing texture: " + path);
                return 0;
            }
            BufferedImage img = ImageIO.read(f);
            return uploadTexture(img);
        } catch (Exception e) {
            System.err.println("[ARMY][MARKERS] load failed: " + path + " err=" + e);
            return 0;
        }
    }

    private int uploadTexture(BufferedImage img) {

        int tex = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, tex);

        int w = img.getWidth();
        int h = img.getHeight();

        java.nio.ByteBuffer buf = org.lwjgl.BufferUtils.createByteBuffer(w * h * 4);

        int[] src = (img.getRaster().getDataBuffer() instanceof DataBufferInt)
                ? ((DataBufferInt) img.getRaster().getDataBuffer()).getData()
                : null;

        if (src != null) {
            for (int argb : src) {
                buf.put((byte) ((argb >> 16) & 0xFF));
                buf.put((byte) ((argb >> 8) & 0xFF));
                buf.put((byte) (argb & 0xFF));
                buf.put((byte) ((argb >> 24) & 0xFF));
            }
        } else {
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int argb = img.getRGB(x, y);
                    buf.put((byte) ((argb >> 16) & 0xFF));
                    buf.put((byte) ((argb >> 8) & 0xFF));
                    buf.put((byte) (argb & 0xFF));
                    buf.put((byte) ((argb >> 24) & 0xFF));
                }
            }
        }

        buf.flip();

        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, buf);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);

        return tex;
    }
}