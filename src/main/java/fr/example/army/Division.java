// file: src/main/java/fr/example/army/Division.java
package fr.example.army;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Division {

    private String id;
    private String name;
    private String owner;

    private int currentCanton;
    private List<Brigade> brigades = new ArrayList<>();

    /**
     * Path de cantons à traverser.
     * pathIndex pointe TOUJOURS vers le prochain canton cible.
     */
    private List<Integer> currentPath;
    private int pathIndex;
    private boolean moving;
    private boolean selected;

    /**
     * Progression SUR LE SEGMENT courant en pixels.
     * Segment courant = currentCanton -> currentPath[pathIndex]
     */
    private float segmentProgressPx;

    /**
     * Position carte interpolée (en pixels map).
     * Sert au rendu fluide entre les centres de cantons.
     */
    private float renderMapX = Float.NaN;
    private float renderMapY = Float.NaN;

    private float organization = 100f;
    private float strength = 100f;

    public Division() {}

    public Division(String id, String name, String owner, int canton) {
        this.id = id;
        this.name = name;
        this.owner = owner;
        this.currentCanton = canton;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getOwner() { return owner; }
    public int getCurrentCanton() { return currentCanton; }
    public List<Brigade> getBrigades() { return brigades; }
    public List<Integer> getCurrentPath() { return currentPath; }

    public boolean isSelected() {
        return selected;
    }

    public boolean isMoving() {
        return moving;
    }

    public int getPathIndex() {
        return pathIndex;
    }

    public float getOrganization() { return organization; }
    public float getStrength() { return strength; }

    public float getRenderMapX() {
        return renderMapX;
    }

    public float getRenderMapY() {
        return renderMapY;
    }

    public boolean hasRenderPosition() {
        return !Float.isNaN(renderMapX) && !Float.isNaN(renderMapY);
    }

    // ✅ Accepts JSON number OR string ("12")
    @JsonProperty("currentCanton")
    public void setCurrentCanton(Object v) {
        if (v == null) return;

        if (v instanceof Number n) {
            currentCanton = n.intValue();
            return;
        }

        String s = String.valueOf(v).trim();
        if (s.isEmpty()) return;

        try {
            currentCanton = Integer.parseInt(s);
        } catch (Exception ignored) {
            // keep previous
        }
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    public void setOrganization(float organization) {
        this.organization = clamp(organization, 0f, 100f);
    }

    public void setStrength(float strength) {
        this.strength = clamp(strength, 0f, 100f);
    }

    /**
     * Définit un ordre de déplacement.
     *
     * Convention :
     * - le path peut commencer par le canton actuel
     * - pathIndex pointe ensuite vers le PROCHAIN canton à atteindre
     */
    public void setCurrentPath(List<Integer> path,
                               Map<Integer, int[]> cantonCenters) {
        if (path == null || path.isEmpty()) {
            clearPath();
            return;
        }

        this.currentPath = new ArrayList<>(path);
        this.segmentProgressPx = 0f;

        if (this.currentPath.size() == 1) {
            Integer only = this.currentPath.get(0);
            if (only != null && only == currentCanton) {
                clearPath();
                ensureRenderPosition(cantonCenters);
                return;
            }
        }

        if (this.currentPath.get(0) != null && this.currentPath.get(0) == currentCanton) {
            this.pathIndex = 1;
        } else {
            this.pathIndex = 0;
        }

        if (this.pathIndex >= this.currentPath.size()) {
            clearPath();
            ensureRenderPosition(cantonCenters);
            return;
        }

        ensureRenderPosition(cantonCenters);
        this.moving = true;
    }

    /**
     * Update continu du mouvement.
     *
     * @param deltaGameMinutes minutes de jeu écoulées depuis le dernier update
     * @param cantonCenters centres des cantons (pixels map)
     * @param minutesPerPixel coût en minutes de jeu pour parcourir 1 pixel
     */
    public void updateMovementByMinutes(float deltaGameMinutes,
                                        Map<Integer, int[]> cantonCenters,
                                        float minutesPerPixel) {
        if (!moving) return;
        if (currentPath == null || currentPath.isEmpty()) {
            clearPath();
            return;
        }
        if (deltaGameMinutes <= 0f) return;
        if (minutesPerPixel <= 0f) return;

        ensureRenderPosition(cantonCenters);

        float remainingBudgetPx = deltaGameMinutes / minutesPerPixel;

        while (remainingBudgetPx > 0f && moving) {

            if (pathIndex < 0 || pathIndex >= currentPath.size()) {
                clearPath();
                snapRenderToCurrentCanton(cantonCenters);
                return;
            }

            int targetCanton = currentPath.get(pathIndex);

            int[] from = cantonCenters == null ? null : cantonCenters.get(currentCanton);
            int[] to   = cantonCenters == null ? null : cantonCenters.get(targetCanton);

            // fallback robuste si centres absents
            if (from == null || to == null) {
                currentCanton = targetCanton;
                pathIndex++;
                segmentProgressPx = 0f;
                snapRenderToCurrentCanton(cantonCenters);

                if (pathIndex >= currentPath.size()) {
                    clearPath();
                    snapRenderToCurrentCanton(cantonCenters);
                }
                continue;
            }

            float dx = to[0] - from[0];
            float dy = to[1] - from[1];
            float segmentLengthPx = (float) Math.hypot(dx, dy);

            // segment nul
            if (segmentLengthPx <= 0.0001f) {
                currentCanton = targetCanton;
                pathIndex++;
                segmentProgressPx = 0f;
                snapRenderToCurrentCanton(cantonCenters);

                if (pathIndex >= currentPath.size()) {
                    clearPath();
                    snapRenderToCurrentCanton(cantonCenters);
                }
                continue;
            }

            float remainingOnSegmentPx = segmentLengthPx - segmentProgressPx;

            if (remainingBudgetPx >= remainingOnSegmentPx) {
                // on termine le segment
                remainingBudgetPx -= remainingOnSegmentPx;

                currentCanton = targetCanton;
                pathIndex++;
                segmentProgressPx = 0f;

                renderMapX = to[0];
                renderMapY = to[1];

                if (pathIndex >= currentPath.size()) {
                    clearPath();
                    snapRenderToCurrentCanton(cantonCenters);
                    return;
                }
            } else {
                // progression partielle sur le segment courant
                segmentProgressPx += remainingBudgetPx;

                float t = segmentProgressPx / segmentLengthPx;
                renderMapX = from[0] + dx * t;
                renderMapY = from[1] + dy * t;

                remainingBudgetPx = 0f;
            }
        }
    }

    public void clearPath() {
        currentPath = null;
        pathIndex = 0;
        moving = false;
        segmentProgressPx = 0f;
    }

    public List<Integer> getRemainingPath() {
        if (!moving || currentPath == null || currentPath.isEmpty()) return null;

        int i = Math.max(0, Math.min(pathIndex, currentPath.size()));
        if (i >= currentPath.size()) return null;

        return currentPath.subList(i, currentPath.size());
    }

    public int getCombatPower() {
        int power = 0;
        for (Brigade b : brigades) power += b.getCombatPower();
        power *= (strength / 100f);
        power *= (organization / 100f);
        return Math.round(power);
    }

    private void ensureRenderPosition(Map<Integer, int[]> cantonCenters) {
        if (hasRenderPosition()) return;
        snapRenderToCurrentCanton(cantonCenters);
    }

    private void snapRenderToCurrentCanton(Map<Integer, int[]> cantonCenters) {
        if (cantonCenters == null) return;

        int[] c = cantonCenters.get(currentCanton);
        if (c == null) return;

        renderMapX = c[0];
        renderMapY = c[1];
    }

    private float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }
}