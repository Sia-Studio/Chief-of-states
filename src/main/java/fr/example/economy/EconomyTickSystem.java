package fr.example.economy;

public class EconomyTickSystem implements Runnable {

    private final CountryEconomy economy;
    private volatile boolean running = true;

    public EconomyTickSystem(CountryEconomy economy) {
        this.economy = economy;
    }

    @Override
    public void run() {

        while (running && !Thread.currentThread().isInterrupted()) {

            try {
                Thread.sleep(1000); // 1 jour économique
            } catch (InterruptedException e) {
                running = false;
                Thread.currentThread().interrupt();
                break;
            }

            // ✅ TICK CENTRALISÉ
            economy.tick();
        }
    }

    public void stop() {
        running = false;
    }
}
