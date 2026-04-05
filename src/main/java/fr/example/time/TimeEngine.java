// file: src/main/java/fr/example/time/TimeEngine.java
package fr.example.time;

import fr.example.GameContext;
import fr.example.game.World;
import fr.example.game.country.CountryRuntime;
import fr.example.modifier.ModifierDurationUnit;

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicBoolean;

public class TimeEngine implements Runnable {

    private static final int MIN_SPEED = 1;
    private static final int MAX_SPEED = 10;
    private static final int MINUTE_LOOP_LIMIT = 1200;

    private final GameTime gameTime;

    private volatile boolean running = true;
    private volatile boolean paused = false;
    private volatile int speed = 1;

    // ✅ atomic => pas de risque “miss”
    private final AtomicBoolean forceDayTickRequested = new AtomicBoolean(false);

    public TimeEngine(GameTime gameTime) {
        this.gameTime = gameTime;
    }

    public GameTime getGameTime() { return gameTime; }
    public boolean isPaused() { return paused; }
    public int getSpeed() { return speed; }
    public void togglePause() { paused = !paused; }
    public void setSpeed(int value) { speed = Math.max(MIN_SPEED, Math.min(MAX_SPEED, value)); }
    public void increaseSpeed() { setSpeed(speed + 1); }
    public void decreaseSpeed() { setSpeed(speed - 1); }
    public void setPaused(boolean v) { paused = v; }
    public void stop() { running = false; }

    public void requestImmediateDayTick() {
        forceDayTickRequested.set(true);
    }

    @Override
    public void run() {

        long prevAbsMin = toAbsMinutes(
                gameTime.getDate(),
                gameTime.getHour(),
                gameTime.getMinute()
        );

        LocalDate prevDate = gameTime.getDate();
        int prevWeek = weekOfYear(prevDate);
        int prevMonth = prevDate.getMonthValue();
        int prevYear = prevDate.getYear();

        while (running && !Thread.currentThread().isInterrupted()) {
            try {
                Thread.sleep(1000);

                if (paused) continue;

                if (forceDayTickRequested.getAndSet(false)) {
                    System.out.println("[TIME] forceDayTick request date=" + gameTime.getDate());
                    onNewDay();
                }

                int deltaMinutes = computeDeltaMinutes(speed);
                if (deltaMinutes <= 0) continue;

                World world = GameContext.getWorldOrNull();

                if (deltaMinutes <= MINUTE_LOOP_LIMIT) {
                    for (int i = 0; i < deltaMinutes; i++) {

                        gameTime.advanceMinutes(1);

                        if (world != null) {
                            try {
                                world.getArmyService().updateMovementByMinutes(1f);
                            } catch (Throwable t) {
                                System.err.println("[TIME] army movement minute update failed: " + t);
                            }
                        }

                        tickModifiers(ModifierDurationUnit.MINUTED);

                        long nowAbsMin = toAbsMinutes(
                                gameTime.getDate(),
                                gameTime.getHour(),
                                gameTime.getMinute()
                        );

                        if ((nowAbsMin / 60) != (prevAbsMin / 60)) {
                            tickModifiers(ModifierDurationUnit.HOURLY);
                        }

                        LocalDate nowDate = gameTime.getDate();
                        if (!nowDate.equals(prevDate)) {
                            prevDate = nowDate;

                            tickModifiers(ModifierDurationUnit.DAILY);
                            onNewDay();

                            int w = weekOfYear(nowDate);
                            int m = nowDate.getMonthValue();
                            int y = nowDate.getYear();

                            if (w != prevWeek) {
                                prevWeek = w;
                                tickModifiers(ModifierDurationUnit.WEEKLY);
                            }
                            if (m != prevMonth) {
                                prevMonth = m;
                                tickModifiers(ModifierDurationUnit.MONTHLY);
                            }
                            if (y != prevYear) {
                                prevYear = y;
                                tickModifiers(ModifierDurationUnit.YEARLY);
                            }
                        }

                        prevAbsMin = nowAbsMin;
                    }
                    continue;
                }

                // Mode "gros delta" : on avance le temps d'un bloc,
                // mais on fait quand même avancer les divisions selon le total de minutes écoulées.
                gameTime.advanceMinutes(deltaMinutes);

                if (world != null) {
                    try {
                        world.getArmyService().updateMovementByMinutes((float) deltaMinutes);
                    } catch (Throwable t) {
                        System.err.println("[TIME] army movement bulk update failed: " + t);
                    }
                }

                long newAbsMin = toAbsMinutes(
                        gameTime.getDate(),
                        gameTime.getHour(),
                        gameTime.getMinute()
                );

                int remainder = (int) (Math.abs(newAbsMin - prevAbsMin) % 60);
                for (int i = 0; i < remainder; i++) {
                    tickModifiers(ModifierDurationUnit.MINUTED);
                }

                long prevHourIndex = prevAbsMin / 60;
                long newHourIndex = newAbsMin / 60;
                long hoursCrossed = newHourIndex - prevHourIndex;
                if (hoursCrossed > 0) {
                    for (long i = 0; i < hoursCrossed; i++) {
                        tickModifiers(ModifierDurationUnit.HOURLY);
                    }
                }

                long prevDayIndex = prevAbsMin / 1440;
                long newDayIndex = newAbsMin / 1440;
                long daysCrossed = newDayIndex - prevDayIndex;

                if (daysCrossed > 0) {
                    for (long i = 0; i < daysCrossed; i++) {
                        LocalDate d = prevDate.plusDays(1);
                        prevDate = d;

                        tickModifiers(ModifierDurationUnit.DAILY);
                        onNewDay();

                        int w = weekOfYear(d);
                        int m = d.getMonthValue();
                        int y = d.getYear();

                        if (w != prevWeek) {
                            prevWeek = w;
                            tickModifiers(ModifierDurationUnit.WEEKLY);
                        }
                        if (m != prevMonth) {
                            prevMonth = m;
                            tickModifiers(ModifierDurationUnit.MONTHLY);
                        }
                        if (y != prevYear) {
                            prevYear = y;
                            tickModifiers(ModifierDurationUnit.YEARLY);
                        }
                    }
                }

                prevAbsMin = newAbsMin;

            } catch (InterruptedException e) {
                running = false;
                Thread.currentThread().interrupt();
            }
        }
    }

    private void onNewDay() {
        System.out.println("[TIME] onNewDay date=" + gameTime.getDate());

        World world = GameContext.getWorldOrNull();
        if (world != null) {
            world.update(); // ✅ source unique du tick journalier
        } else {
            System.out.println("[TIME] onNewDay: world is null");
        }

        CountryRuntime player = GameContext.getPlayerCountryOrNull();
        System.out.println("[TIME] onNewDay player=" + (player == null ? "null" : player.getId()));
    }

    private void tickModifiers(ModifierDurationUnit unit) {
        World world = GameContext.getWorldOrNull();
        if (world == null) return;

        for (CountryRuntime c : world.getCountries()) {
            if (c != null && c.getModifiers() != null) {
                c.getModifiers().tick(unit);
            }
        }
    }

    private static int computeDeltaMinutes(int speed) {
        int s = Math.max(MIN_SPEED, Math.min(MAX_SPEED, speed));
        int v = 1;
        for (int i = 1; i < s; i++) v *= 3;
        return v;
    }

    private static long toAbsMinutes(LocalDate date, int hour, int minute) {
        long day = (date == null) ? 0L : date.toEpochDay();
        long minOfDay = (long) Math.max(0, hour) * 60L + (long) Math.max(0, minute);
        return day * 1440L + minOfDay;
    }

    private static int weekOfYear(LocalDate d) {
        int doy = d.getDayOfYear();
        return ((doy - 1) / 7) + 1;
    }
}