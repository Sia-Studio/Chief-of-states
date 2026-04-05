// file: src/main/java/fr/example/game/StartupLoader.java
package fr.example.game;

import fr.example.diplomacy.DiplomaticActionService;
import fr.example.map.State;
import fr.example.map.StateLoader;
import fr.example.map.StateMapRenderer;
import fr.example.map.cantons.CantonBorderCacheService;
import fr.example.map.country.CountryData;
import fr.example.map.country.CountryService;
import fr.example.map.ui.CantonCsvLoader;
import fr.example.translations.TranslationManager;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;

public final class StartupLoader {

    private StartupLoader() {}

    public static StartupData load() throws Exception {

        int cpu = Runtime.getRuntime().availableProcessors();
        int threads = Math.max(2, Math.min(cpu - 1, 12));

        ExecutorService pool = Executors.newFixedThreadPool(threads, r -> {
            Thread t = new Thread(r);
            t.setName("startup-loader-" + t.getId());
            t.setDaemon(true);
            return t;
        });

        long t0 = System.nanoTime();

        try {
            CompletableFuture<List<CountryData>> countriesFuture =
                    CompletableFuture.supplyAsync(() -> {
                        long s = System.nanoTime();
                        List<CountryData> out = CountryService.loadAll();
                        long e = System.nanoTime();
                        System.out.println("[STARTUP] countries ms=" + ((e - s) / 1_000_000.0));
                        return out;
                    }, pool);

            CompletableFuture<Void> cantonDistributionFuture =
                    CompletableFuture.runAsync(() -> {
                        long s = System.nanoTime();
                        fr.example.map.cantons.CantonDistributionService.loadAll();
                        long e = System.nanoTime();
                        System.out.println("[STARTUP] canton_distribution ms=" + ((e - s) / 1_000_000.0));
                    }, pool);

            CompletableFuture<Map<Integer, Integer>> rgbToCantonFuture =
                    CompletableFuture.supplyAsync(() -> {
                        long s = System.nanoTime();
                        try {
                            Map<Integer, Integer> out = CantonCsvLoader.load();
                            long e = System.nanoTime();
                            System.out.println("[STARTUP] cantons_csv ms=" + ((e - s) / 1_000_000.0));
                            return out;
                        } catch (Exception ex) {
                            throw new CompletionException(ex);
                        }
                    }, pool);

            CompletableFuture<Void> translationsFuture =
                    CompletableFuture.runAsync(() -> {
                        long s = System.nanoTime();
                        TranslationManager.init();
                        TranslationManager.setLanguage("french");
                        long e = System.nanoTime();
                        System.out.println("[STARTUP] translations ms=" + ((e - s) / 1_000_000.0));
                    }, pool);

            CompletableFuture<Void> diplomacyActionsFuture =
                    CompletableFuture.runAsync(() -> {
                        long s = System.nanoTime();
                        DiplomaticActionService.loadAll();
                        long e = System.nanoTime();
                        System.out.println("[STARTUP] diplomatic_actions ms=" + ((e - s) / 1_000_000.0));
                    }, pool);

            CompletableFuture<Void> borderCacheFuture =
                    CompletableFuture.runAsync(() -> {
                        long s = System.nanoTime();
                        CantonBorderCacheService.ensureCacheLoaded();
                        long e = System.nanoTime();
                        System.out.println("[STARTUP] canton_border_cache ms=" + ((e - s) / 1_000_000.0));
                    }, pool);

            List<CountryData> countryList = countriesFuture.get();

            Map<String, CountryData> countries = new HashMap<>();
            for (CountryData c : countryList) {
                if (c == null || c.getId() == null || c.getId().isBlank()) continue;
                countries.put(c.getId(), c);
            }

            CompletableFuture<Map<String, State>> statesFuture =
                    CompletableFuture.supplyAsync(() -> {
                        long s = System.nanoTime();
                        try {
                            Map<String, State> out = StateLoader.loadAllStates(countries);
                            long e = System.nanoTime();
                            System.out.println("[STARTUP] states ms=" + ((e - s) / 1_000_000.0));
                            return out;
                        } catch (Exception ex) {
                            throw new CompletionException(ex);
                        }
                    }, pool);

            CompletableFuture<Map<String, Integer>> ownerColorsFuture =
                    CompletableFuture.supplyAsync(() -> {
                        long s = System.nanoTime();
                        Map<String, Integer> out = CountryService.buildOwnerColors();
                        long e = System.nanoTime();
                        System.out.println("[STARTUP] owner_colors ms=" + ((e - s) / 1_000_000.0));
                        return out;
                    }, pool);

            Map<String, State> states = statesFuture.get();
            Map<Integer, Integer> rgbToCanton = rgbToCantonFuture.get();
            Map<String, Integer> ownerColors = ownerColorsFuture.get();

            cantonDistributionFuture.get();
            translationsFuture.get();
            diplomacyActionsFuture.get();
            borderCacheFuture.get();

            // ✅ Une seule construction politique/vectorielle
            long sRender = System.nanoTime();

            StateMapRenderer stateMapRenderer = new StateMapRenderer();
            BufferedImage politicalMap = stateMapRenderer.renderStates(
                    states,
                    rgbToCanton,
                    ownerColors,
                    false, // pas de borders baked
                    true   // rebuild vector shapes UNE FOIS
            );

            long eRender = System.nanoTime();
            System.out.println("[STARTUP] political_map + vector_shapes ms=" + ((eRender - sRender) / 1_000_000.0));

            StartupData data = new StartupData();
            data.countryList = countryList;
            data.countries = countries;
            data.states = states;
            data.rgbToCanton = rgbToCanton;
            data.ownerColors = ownerColors;
            data.stateMapRenderer = stateMapRenderer;
            data.politicalMap = politicalMap;

            long t1 = System.nanoTime();
            System.out.println("[STARTUP] total parallel load ms=" + ((t1 - t0) / 1_000_000.0));

            return data;

        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof Exception ex) {
                throw ex;
            }
            throw new RuntimeException("StartupLoader failed", cause);
        } finally {
            pool.shutdown();
        }
    }
}