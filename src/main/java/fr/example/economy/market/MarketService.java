// file: src/main/java/fr/example/economy/market/MarketService.java
package fr.example.economy.market;

import fr.example.economy.CountryEconomy;
import fr.example.economy.ResourceType;
import fr.example.game.country.CountryRuntime;
import fr.example.economy.resource.ResourceDefinition;
import fr.example.economy.resource.ResourceDefinitionLoader;

import java.util.Map;
import java.util.WeakHashMap;

public final class MarketService {

    private MarketService() {}

    public static void recordSupply(CountryRuntime country, String resourceId, long producedAmount) {
        if (country == null) return;
        if (resourceId == null || resourceId.isBlank()) return;
        if (producedAmount <= 0L) return;

        try {
            MarketRuntime mr = getOrCreate(country);
            mr.addSupply(resourceId.trim(), producedAmount);
        } catch (Throwable ignored) {}
    }

    private static final Map<CountryRuntime, MarketRuntime> RUNTIMES =
            new WeakHashMap<>();

    public static MarketRuntime getOrCreate(CountryRuntime country) {
        if (country == null) return new MarketRuntime();
        return RUNTIMES.computeIfAbsent(country, c -> new MarketRuntime());
    }

    /**
     * ✅ Mode simple (legacy) :
     * - price = unitPrice(resourceId) * amount
     * - débite MONEY (enum) et crédite eco.addResource(resourceId, amount)
     *
     * (⚠️ pas de custom duty ici, car pas de CountryRuntime)
     */
    public static boolean tryBuy(CountryEconomy eco, String resourceId, long amount) {
        if (eco == null) return false;
        if (resourceId == null || resourceId.isBlank()) return false;
        if (amount <= 0) return true;

        long money = eco.get(ResourceType.MONEY);

        long unitPrice = unitPrice(resourceId);
        long cost = unitPrice * amount;

        if (money < cost) {
            return false;
        }

        eco.add(ResourceType.MONEY, -cost);
        eco.addResource(resourceId, amount);

        return true;
    }

    /**
     * ✅ Mode Country (Lakoka) :
     * - applique custom duty (%)
     * - coût total = baseCost + duty
     * - débite MONEY du total
     * - crédite ressource
     * - enregistre revenue duty en stat MarketRuntime (debug/UI)
     * - ✅ NEW: enregistre DEMAND (offre/demande)
     */
    public static boolean tryBuy(CountryRuntime buyer, String resourceId, long amount) {
        if (buyer == null) return false;

        CountryEconomy eco = null;
        try { eco = buyer.getEconomy(); } catch (Throwable ignored) {}
        if (eco == null) return false;

        if (resourceId == null || resourceId.isBlank()) return false;
        if (amount <= 0) return true;

        String resId = resourceId.trim();

        long money = eco.get(ResourceType.MONEY);

        long unitPrice = unitPrice(resId);
        long baseCost = unitPrice * amount;

        MarketRuntime mr = getOrCreate(buyer);

        long dutyPercent = 0L;
        try { dutyPercent = mr.getCustomDuty(resId); } catch (Throwable ignored) {}

        long duty = 0L;
        if (baseCost > 0 && dutyPercent > 0) {
            duty = (baseCost * dutyPercent) / 100L;
            if (duty < 0L) duty = 0L;
        }

        long total = baseCost + duty;
        if (total < 0L) total = 0L;

        if (money < total) {
            return false;
        }

        eco.add(ResourceType.MONEY, -total);
        eco.addResource(resId, amount);

        if (duty > 0L) {
            mr.addCustomDutyRevenue(duty);
        }

        // ✅ NEW: demande augmente quand on achète / importe
        try { mr.addDemand(resId, amount); } catch (Throwable ignored) {}

        return true;
    }

    /** Base cost unitaire (resources.json.cost) */
    public static long unitPrice(String resourceId) {
        if (resourceId == null || resourceId.isBlank()) return 1L;
        ResourceDefinition def = ResourceDefinitionLoader.get(resourceId.trim());
        if (def == null) return 1L;
        long c = def.getCost();
        return (c <= 0L) ? 1L : c;
    }

    /** Coût courant dynamique (fallback base) */
    public static double currentUnitPrice(CountryRuntime country, String resourceId) {
        if (resourceId == null || resourceId.isBlank()) return 1.0;
        long base = unitPrice(resourceId);
        if (country == null) return (double) base;

        MarketRuntime mr = getOrCreate(country);
        double v = mr.getCurrentCostOrDefault(resourceId.trim(), (double) base);
        if (v <= 0.0) return (double) base;
        return v;
    }
}