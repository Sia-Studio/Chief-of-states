package fr.example.game.politics;

public final class PoliticalService {

    private final PoliticalStats stats;

    public PoliticalService(PoliticalStats stats) {
        this.stats = stats;
    }

    /**
     * Appelé UNE FOIS PAR JOUR par le TimeEngine
     */
    public void onNewDay() {
        stats.addInfluence(1f);
        stats.addAdminPoints(1f);
    }

    public PoliticalStats getStats() {
        return stats;
    }
}
