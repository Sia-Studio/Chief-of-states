// file: src/main/java/fr/example/economy/CountryEconomy.java
package fr.example.economy;

import fr.example.economy.modifier.ModifierContainer;
import fr.example.economy.modifier.ModifierKeys;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

public class CountryEconomy {

    // =================================================
    // LEGACY STOCK (enum)
    // =================================================
    private final Map<ResourceType, Long> stock =
            new EnumMap<>(ResourceType.class);

    // =================================================
    // NEW STOCK (string ids from resources.json)
    // ex: "coal", "iron", "steel", "oil", "wheat"
    // =================================================
    private final Map<String, Long> resources =
            new HashMap<>();

    /**
     * ⚠️ Legacy container (keep for backward compat / future use).
     * The real country-wide modifiers live in CountryRuntime.getModifiers().
     */
    private final ModifierContainer modifiers =
            new ModifierContainer();

    // =========================
    // TAXATION (player rates 0..100)
    // =========================
    private final EnumMap<TaxClass, Integer> taxRates =
            new EnumMap<>(TaxClass.class);

    /**
     * Si non-null, la taxation vise uniquement ce jobId (ex: "worker" / "farmer").
     * (Le calcul réel sera branché quand ton système jobs/revenus est prêt.)
     */
    private String taxJobOnly = null;

    public CountryEconomy() {
        for (ResourceType r : ResourceType.values()) {
            stock.put(r, 0L);
        }
        taxRates.put(TaxClass.LOWER,  10);
        taxRates.put(TaxClass.MIDDLE, 15);
        taxRates.put(TaxClass.UPPER,  25);
    }

    // =================================================
    // TICK (legacy money from INDUSTRY enum)
    // =================================================

    /**
     * Backward-compatible tick.
     * If you can, prefer tick(countryModifiers) called from CountryRuntime.
     */
    public void tick() {
        tick(null);
    }

    /**
     * ✅ NEW: tick using the COUNTRY modifiers (laws, national spirits, etc.).
     * This fixes "money doesn't update" when money-income modifiers live on CountryRuntime.
     */
    public void tick(ModifierContainer countryModifiers) {

        long industry = stock.getOrDefault(ResourceType.INDUSTRY, 0L);

        ModifierContainer modsToUse =
                (countryModifiers != null ? countryModifiers : this.modifiers);

        double money =
                EconomyCalculator.applyModifiers(
                        industry * 10.0,
                        ModifierKeys.MONEY_INCOME,
                        modsToUse
                );

        stock.put(
                ResourceType.MONEY,
                stock.getOrDefault(ResourceType.MONEY, 0L)
                        + Math.round(money)
        );
    }

    // =========================
    // TAX JOB ONLY
    // =========================
    public String getTaxJobOnly() {
        return taxJobOnly;
    }

    public void setTaxJobOnly(String jobId) {
        if (jobId != null) {
            jobId = jobId.trim();
            if (jobId.isBlank()) jobId = null;
        }
        this.taxJobOnly = jobId;
    }

    // =========================
    // TAXES API
    // =========================
    public int getTaxRate(TaxClass cls) {
        if (cls == null) return 0;
        return Math.max(0, Math.min(100, taxRates.getOrDefault(cls, 0)));
    }

    public void setTaxRate(TaxClass cls, int rate) {
        if (cls == null) return;
        int v = rate;
        if (v < 0) v = 0;
        if (v > 100) v = 100;
        taxRates.put(cls, v);
    }

    public Map<TaxClass, Integer> getTaxRatesSnapshot() {
        return Map.copyOf(taxRates);
    }

    // =========================
    // MODIFIERS
    // =========================
    public ModifierContainer getModifiers() {
        return modifiers;
    }

    // =================================================
    // LEGACY ENUM API
    // =================================================
    public long get(ResourceType type) {
        return stock.getOrDefault(type, 0L);
    }

    /** ✅ NEW: set (utile pour reset INDUSTRY chaque jour) */
    public void set(ResourceType type, long value) {
        if (type == null) return;
        stock.put(type, Math.max(0L, value));
    }

    public Map<ResourceType, Long> getStock() {
        return Map.copyOf(stock);
    }

    public void add(ResourceType type, long delta) {
        if (type == null) return;

        long cur = stock.getOrDefault(type, 0L);
        long next = cur + delta;
        if (next < 0L) next = 0L;

        stock.put(type, next);
    }

    public void addProduction(EconomyStock production) {
        for (var e : production.getAll().entrySet()) {
            ResourceType type = e.getKey();
            long amount = e.getValue().longValue();
            add(type, amount);
        }
    }

    // =================================================
    // ✅ NEW STRING RESOURCES API
    // =================================================
    public long getResource(String id) {
        if (id == null) return 0L;
        String k = id.trim().toLowerCase();
        if (k.isBlank()) return 0L;
        return Math.max(0L, resources.getOrDefault(k, 0L));
    }

    public void setResource(String id, long value) {
        if (id == null) return;
        String k = id.trim().toLowerCase();
        if (k.isBlank()) return;
        resources.put(k, Math.max(0L, value));
    }

    public void addResource(String id, long delta) {
        if (id == null) return;
        String k = id.trim().toLowerCase();
        if (k.isBlank()) return;

        long cur = resources.getOrDefault(k, 0L);
        long next = cur + delta;
        if (next < 0L) next = 0L;

        resources.put(k, next);
    }

    /**
     * Tente de consommer, retourne false si insuffisant.
     */
    public boolean tryConsumeResource(String id, long amount) {
        if (amount <= 0) return true;
        long have = getResource(id);
        if (have < amount) return false;
        addResource(id, -amount);
        return true;
    }

    public Map<String, Long> getResourcesSnapshot() {
        if (resources.isEmpty()) return Collections.emptyMap();
        return Map.copyOf(resources);
    }
}