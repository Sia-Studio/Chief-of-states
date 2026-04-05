package fr.example.game.politics;

/**
 * Stats politiques globales du pays joueur.
 * Source de vérité unique pour décisions et events.
 */
public final class PoliticalStats {

    private float stability = 50f;
    private float warSupport = 50f;
    private float legitimacy = 0f;
    private float influence = 0f;
    private float adminPoints = 0f;

    // =========================
    // STABILITY
    // =========================

    public float getStability() {
        return stability;
    }

    public void setStability(float v) {
        stability = clamp(v);
    }

    public void addStability(float v) {
        stability = clamp(stability + v);
    }

    // =========================
    // WAR SUPPORT
    // =========================

    public float getWarSupport() {
        return warSupport;
    }

    public void setWarSupport(float v) {
        warSupport = clamp(v);
    }

    public void addWarSupport(float v) {
        warSupport = clamp(warSupport + v);
    }

    // =========================
    // LEGITIMACY
    // =========================

    public float getLegitimacy() {
        return legitimacy;
    }

    public void setLegitimacy(float v) {
        legitimacy = clamp(v);
    }

    public void addLegitimacy(float v) {
        legitimacy = clamp(legitimacy + v);
    }

    // =========================
    // INFLUENCE POLITIQUE
    // =========================

    public float getInfluence() {
        return influence;
    }

    public void setInfluence(float v) {
        influence = v;
    }

    public void addInfluence(float v) {
        influence += v;
    }

    // =========================
    // ADMIN POINTS
    // =========================

    public float getAdminPoints() {
        return adminPoints;
    }

    public void setAdminPoints(float v) {
        adminPoints = Math.max(0f, v);
    }

    public void addAdminPoints(float v) {
        adminPoints = Math.max(0f, adminPoints + v);
    }

    // =========================
    // UTILS
    // =========================

    private float clamp(float v) {
        return Math.max(0f, Math.min(100f, v));
    }
}
