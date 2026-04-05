// file: src/main/java/fr/example/economy/market/MarketRuntime.java
package fr.example.economy.market;

import java.util.HashMap;
import java.util.Map;

public final class MarketRuntime {

    // =========================================================
    // STOCK / IMPORT MIN
    // =========================================================
    private final Map<String, Long> stockByResourceId = new HashMap<>();
    private final Map<String, Long> minImportedByResourceId = new HashMap<>();

    // =========================================================
    // EXPORT (% 0..100)
    // =========================================================
    private final Map<String, Long> exportByResourceId = new HashMap<>();

    // =========================================================
    // CUSTOM DUTY (% 0..100)
    // =========================================================
    private final Map<String, Long> customDutyByResourceId = new HashMap<>();
    private long customDutyRevenueTotal = 0L;

    // =========================================================
    // ✅ OFFER / DEMAND (journalier)
    // =========================================================
    private final Map<String, Long> supplyByResourceId = new HashMap<>();
    private final Map<String, Long> demandByResourceId = new HashMap<>();

    // =========================================================
    // ✅ PRIX COURANT (double)
    // =========================================================
    private final Map<String, Double> currentCostByResourceId = new HashMap<>();

    // =========================================================
    // STOCK
    // =========================================================
    public long getStock(String resourceId) {
        if (resourceId == null) return 0L;
        return stockByResourceId.getOrDefault(resourceId.trim(), 0L);
    }

    public void setStock(String resourceId, long value) {
        if (resourceId == null) return;
        stockByResourceId.put(resourceId.trim(), Math.max(0L, value));
    }

    public void addStock(String resourceId, long delta) {
        if (resourceId == null) return;
        String id = resourceId.trim();
        setStock(id, getStock(id) + delta);
    }

    // =========================================================
    // MIN IMPORTED
    // =========================================================
    public long getMinImported(String resourceId) {
        if (resourceId == null) return 0L;
        return minImportedByResourceId.getOrDefault(resourceId.trim(), 0L);
    }

    public void setMinImported(String resourceId, long value) {
        if (resourceId == null) return;
        minImportedByResourceId.put(resourceId.trim(), Math.max(0L, value));
    }

    // =========================================================
    // EXPORT
    // =========================================================
    public long getExport(String resourceId) {
        if (resourceId == null) return 0L;
        return exportByResourceId.getOrDefault(resourceId.trim(), 0L);
    }

    public void setExport(String resourceId, long value) {
        if (resourceId == null) return;
        long v = value;
        if (v < 0L) v = 0L;
        if (v > 100L) v = 100L;
        exportByResourceId.put(resourceId.trim(), v);
    }

    // =========================================================
    // CUSTOM DUTY
    // =========================================================
    public long getCustomDuty(String resourceId) {
        if (resourceId == null) return 0L;
        return customDutyByResourceId.getOrDefault(resourceId.trim(), 0L);
    }

    /** Alias compat (certains codes appellent getCustomDutyPercent) */
    public long getCustomDutyPercent(String resourceId) {
        return getCustomDuty(resourceId);
    }

    public void setCustomDuty(String resourceId, long value) {
        if (resourceId == null) return;
        long v = value;
        if (v < 0L) v = 0L;
        if (v > 100L) v = 100L;
        customDutyByResourceId.put(resourceId.trim(), v);
    }

    /** Alias compat (si tu as déjà un setCustomDutyPercent quelque part) */
    public void setCustomDutyPercent(String resourceId, long value) {
        setCustomDuty(resourceId, value);
    }

    public void addCustomDutyRevenue(long amount) {
        if (amount <= 0L) return;
        customDutyRevenueTotal += amount;
        if (customDutyRevenueTotal < 0L) customDutyRevenueTotal = Long.MAX_VALUE;
    }

    public long getCustomDutyRevenueTotal() {
        return customDutyRevenueTotal;
    }

    // =========================================================
    // OFFER / DEMAND
    // =========================================================
    public void addSupply(String resourceId, long amount) {
        if (resourceId == null || resourceId.isBlank()) return;
        if (amount <= 0L) return;
        String id = resourceId.trim();
        supplyByResourceId.put(id, supplyByResourceId.getOrDefault(id, 0L) + amount);
    }

    public void addDemand(String resourceId, long amount) {
        if (resourceId == null || resourceId.isBlank()) return;
        if (amount <= 0L) return;
        String id = resourceId.trim();
        demandByResourceId.put(id, demandByResourceId.getOrDefault(id, 0L) + amount);
    }

    public long getSupply(String resourceId) {
        if (resourceId == null) return 0L;
        return supplyByResourceId.getOrDefault(resourceId.trim(), 0L);
    }

    public long getDemand(String resourceId) {
        if (resourceId == null) return 0L;
        return demandByResourceId.getOrDefault(resourceId.trim(), 0L);
    }

    public void resetDailySupplyDemand() {
        supplyByResourceId.clear();
        demandByResourceId.clear();
    }

    // =========================================================
    // CURRENT COST
    // =========================================================
    public void setCurrentCost(String resourceId, double cost) {
        if (resourceId == null || resourceId.isBlank()) return;
        String id = resourceId.trim();
        double v = cost;
        if (Double.isNaN(v) || Double.isInfinite(v)) v = 1.0;
        if (v < 0.01) v = 0.01;
        currentCostByResourceId.put(id, v);
    }

    public double getCurrentCostOrDefault(String resourceId, double def) {
        if (resourceId == null) return def;
        return currentCostByResourceId.getOrDefault(resourceId.trim(), def);
    }
}