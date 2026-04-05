package fr.example.diplomacy;

public class DiplomacyTickSystem implements Runnable {

    private volatile boolean running = true;

    @Override
    public void run() {

        while (running && !Thread.currentThread().isInterrupted()) {

            try {
                // Tick diplomatique journalier
                tickDay();

                // 1 jour = 1 seconde (exemple)
                Thread.sleep(1000);

            } catch (InterruptedException e) {
                running = false;
                Thread.currentThread().interrupt();
            }
        }
    }

    private void tickDay() {
        // TODO : évolution automatique des relations
        // Exemple : baisse lente de l'opinion
        // DiplomacyService.globalDecay();
    }

    public void stop() {
        running = false;
    }
}
