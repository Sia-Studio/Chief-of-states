// file: src/main/java/fr/example/laws/LawEnactmentService.java
package fr.example.laws;

import fr.example.effects.cost.CompositeCost;
import fr.example.game.World;
import fr.example.game.country.CountryRuntime;

import java.util.HashMap;
import java.util.Map;

/**
 * LawEnactmentService — gère la promulgation (days_to_enact).
 *
 * - on_click_cost : payé au clic du joueur ("voter" / "lancer")
 * - on_enact_cost : payé au DÉMARRAGE de la promulgation (startEnact)
 * - days_to_enact : countdown jour par jour (tickDay)
 *
 * Stockage:
 *   ENACTMENTS[countryId + "|" + slotId] = state
 *
 * ✅ Fix:
 * - thread-safe pour GUI + tick temps
 * - getOrNull retourne un snapshot défensif
 */
public final class LawEnactmentService {

    private static final Object LOCK = new Object();
    private static final Map<String, LawEnactmentState> ENACTMENTS = new HashMap<>();

    private LawEnactmentService() {}

    // =================================================
    // PUBLIC API
    // =================================================

    /** Clé unique (countryId + slotId) */
    private static String key(String countryId, String slotId) {
        return (countryId == null ? "?" : countryId) + "|" + (slotId == null ? "?" : slotId);
    }

    /** Snapshot défensif pour lecture GUI */
    public static LawEnactmentState getOrNull(CountryRuntime country, String slotId) {
        if (country == null || slotId == null) return null;

        synchronized (LOCK) {
            LawEnactmentState st = ENACTMENTS.get(key(country.getId(), slotId));
            if (st == null) return null;

            LawEnactmentState copy = new LawEnactmentState(
                    st.getCountryId(),
                    st.getSlotId(),
                    st.getLawId(),
                    st.getTotalDays()
            );

            int remaining = Math.max(0, st.getRemainingDays());
            int total = Math.max(0, st.getTotalDays());

            // ramène le snapshot au même remainingDays
            int toConsume = Math.max(0, total - remaining);
            for (int i = 0; i < toConsume; i++) {
                copy.tickOneDay();
            }

            return copy;
        }
    }

    /** Annule (si tu veux un bouton "cancel") */
    public static void cancel(CountryRuntime country, String slotId) {
        if (country == null || slotId == null) return;

        synchronized (LOCK) {
            ENACTMENTS.remove(key(country.getId(), slotId));
        }
    }

    /**
     * Étape 1 — click du joueur pour tenter de voter cette loi.
     * 👉 paie on_click_cost (si possible).
     */
    public static boolean payOnClickCost(CountryRuntime country, Law law) {
        if (country == null || law == null) return false;

        CompositeCost cost = LawCostUtils.toCompositeCost(law.getOnClickCost());
        if (cost.isEmpty()) return true;

        if (!cost.canPay(country)) return false;
        cost.apply(country);
        return true;
    }

    /**
     * Étape 2 — démarrage de la promulgation.
     * 👉 paie on_enact_cost + crée un enactment si days_to_enact > 0,
     * sinon applique immédiatement.
     *
     * @param forceApplyIfZeroDays si true: applique direct si days_to_enact==0
     */
    public static boolean startEnact(
            CountryRuntime country,
            String slotId,
            Law law,
            boolean forceApplyIfZeroDays
    ) {
        if (country == null || slotId == null || slotId.isBlank() || law == null) return false;

        String k = key(country.getId(), slotId);

        synchronized (LOCK) {
            // 1) si déjà en cours sur ce slot -> refuse
            if (ENACTMENTS.containsKey(k)) {
                System.out.println("[LAW][ENACT] already running: " + ENACTMENTS.get(k));
                return false;
            }
        }

        // 2) paie on_enact_cost
        CompositeCost enactCost = LawCostUtils.toCompositeCost(law.getOnEnactCost());
        if (!enactCost.isEmpty()) {
            if (!enactCost.canPay(country)) {
                System.out.println("[LAW][ENACT] cannot pay on_enact_cost for " + country.getId()
                        + " slot=" + slotId + " law=" + law.getId()
                        + " cost=" + law.getOnEnactCost());
                return false;
            }
            enactCost.apply(country);
        }

        int days = Math.max(0, law.getDaysToEnact());

        // 3) si 0 jours -> applique tout de suite
        if (days <= 0) {
            if (forceApplyIfZeroDays) {
                boolean ok = LawService.applyLawById(
                        country,
                        slotId,
                        law.getId(),
                        fr.example.GameContext.getConditionContextOrNull(),
                        country.getPartyContext(),
                        fr.example.GameContext.getConditionEvaluatorOrNull(),
                        true
                );
                System.out.println("[LAW][ENACT] applyNow days=0 -> " + (ok ? "OK" : "FAIL")
                        + " country=" + country.getId() + " slot=" + slotId + " law=" + law.getId());
                return ok;
            }
            return true;
        }

        // 4) crée l'enactment
        LawEnactmentState st = new LawEnactmentState(country.getId(), slotId, law.getId(), days);

        synchronized (LOCK) {
            ENACTMENTS.put(k, st);
        }

        System.out.println("[LAW][ENACT] START " + st);
        return true;
    }

    /**
     * Tick 1 jour pour un pays.
     * Quand remainingDays arrive à 0 -> apply law et retire l'enactment.
     */
    public static void tickDay(CountryRuntime country) {
        if (country == null) return;

        Map<String, LawEnactmentState> snapshot;

        synchronized (LOCK) {
            snapshot = new HashMap<>(ENACTMENTS);
        }

        for (Map.Entry<String, LawEnactmentState> e : snapshot.entrySet()) {
            LawEnactmentState st = e.getValue();
            if (st == null) continue;

            if (!country.getId().equals(st.getCountryId())) continue;

            boolean doneNow = false;
            LawEnactmentState live;

            synchronized (LOCK) {
                live = ENACTMENTS.get(e.getKey());
                if (live == null) continue;

                if (!country.getId().equals(live.getCountryId())) continue;

                live.tickOneDay();

                doneNow = live.isDone();

                System.out.println("[LAW][ENACT][TICK] country=" + country.getId()
                        + " slot=" + live.getSlotId()
                        + " law=" + live.getLawId()
                        + " remaining=" + live.getRemainingDays()
                        + "/" + live.getTotalDays());
            }

            if (doneNow) {
                boolean ok = LawService.applyLawById(
                        country,
                        live.getSlotId(),
                        live.getLawId(),
                        fr.example.GameContext.getConditionContextOrNull(),
                        country.getPartyContext(),
                        fr.example.GameContext.getConditionEvaluatorOrNull(),
                        true
                );

                synchronized (LOCK) {
                    ENACTMENTS.remove(e.getKey());
                }

                System.out.println("[LAW][ENACT] COMPLETE "
                        + (ok ? "OK" : "FAIL") + " " + live);
            }
        }
    }

    /**
     * Tick global (si tu préfères appeler une fois par jour).
     * Appelle tickDay sur tous les pays du world si dispo.
     */
    public static void tickDayAll(World world) {
        if (world == null) return;
        try {
            for (CountryRuntime c : world.getCountries()) {
                if (c != null) tickDay(c);
            }
        } catch (Throwable t) {
            // no crash
        }
    }
}