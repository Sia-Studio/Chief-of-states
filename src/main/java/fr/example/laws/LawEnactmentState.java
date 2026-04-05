// file: src/main/java/fr/example/laws/LawEnactmentState.java
package fr.example.laws;

/**
 * LawEnactmentState — une promulgation en cours pour un slot donné.
 * Règle: 1 enactment max par (countryId, slotId).
 */
public final class LawEnactmentState {

    private final String countryId;
    private final String slotId;
    private final String lawId;

    private final int totalDays;
    private int remainingDays;

    public LawEnactmentState(String countryId, String slotId, String lawId, int totalDays) {
        this.countryId = countryId;
        this.slotId = slotId;
        this.lawId = lawId;

        this.totalDays = Math.max(0, totalDays);
        this.remainingDays = Math.max(0, totalDays);
    }

    public String getCountryId() { return countryId; }
    public String getSlotId() { return slotId; }
    public String getLawId() { return lawId; }

    public int getTotalDays() { return totalDays; }
    public int getRemainingDays() { return remainingDays; }

    public boolean isDone() { return remainingDays <= 0; }

    /** tick 1 jour (min 0) */
    public void tickOneDay() {
        if (remainingDays > 0) remainingDays--;
    }

    @Override
    public String toString() {
        return "LawEnactmentState{country=" + countryId
                + ", slot=" + slotId
                + ", law=" + lawId
                + ", remaining=" + remainingDays + "/" + totalDays + "}";
    }
}