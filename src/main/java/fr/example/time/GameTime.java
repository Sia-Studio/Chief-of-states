package fr.example.time;

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public class GameTime {

    private final AtomicReference<LocalDate> date =
            new AtomicReference<>(LocalDate.of(2055, 1, 1));

    private final AtomicInteger minutes = new AtomicInteger(0);

    // =================================================
    // ADVANCE
    // =================================================
    public void advanceMinutes(int m) {

        int total = minutes.addAndGet(m);

        while (total >= 1440) {
            total -= 1440;
            minutes.set(total);
            date.updateAndGet(d -> d.plusDays(1));
        }
    }

    // =================================================
    // GETTERS (DATA)
    // =================================================
    public LocalDate getDate() {
        return date.get();
    }

    public int getHour() {
        return minutes.get() / 60;
    }

    public int getMinute() {
        return minutes.get() % 60;
    }

    // =================================================
    // FORMATTED STRINGS (GUI)
    // =================================================

    /** Utilisé par DatePanel */
    public String getDateString() {
        LocalDate d = date.get();
        return String.format(
                "%04d-%02d-%02d",
                d.getYear(),
                d.getMonthValue(),
                d.getDayOfMonth()
        );
    }

    /** Utilisable plus tard (debug, tooltip, etc.) */
    public String getDateTimeString() {

        LocalDate d = date.get();

        return String.format(
                "%04d-%02d-%02d %02d:%02d",
                d.getYear(),
                d.getMonthValue(),
                d.getDayOfMonth(),
                getHour(),
                getMinute()
        );
    }
}
