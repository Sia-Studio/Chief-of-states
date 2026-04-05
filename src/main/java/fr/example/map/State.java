// file: src/main/java/fr/example/map/State.java
package fr.example.map;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import fr.example.map.cantons.CantonDistributionService;

import javax.swing.*;
import java.util.*;

/**
 * 🔥 State (DATA-DRIVEN, SAFE)
 *
 * + population_type (pourcentages) :
 *   - retraités / handicapés / employés / sans-emploi / enfants
 *   - normalisé sur 100% de la population du state.
 */
public class State {

    // =================================================
    // RULES
    // =================================================
    private static final int SLOTS_PER_CANTON = 5;

    // =========================
    // CORE (JSON)
    // =========================
    private String id;
    private String owner;
    private List<Integer> cantons = new ArrayList<>();
    private String type = "land";

    // =========================
    // CLAIMS (JSON) ✅
    // =========================
    @JsonProperty("legitimate_claim")
    private List<String> legitimateClaim = new ArrayList<>();

    @JsonProperty("fragile_claim")
    private List<String> fragileClaim = new ArrayList<>();

    // =========================
    // SOCIO-ÉCONOMIE (JSON)
    // =========================
    private long population = 0;
    private long manpower = 0;

    /**
     * ✅ population_type = pourcentages (pas des valeurs absolues)
     * Exemple JSON:
     * population_type = { retraités=5, handicapés=10, employés=30, sans-emploi=40, enfants=15 }
     */
    @JsonProperty("population_type")
    private Map<String, Integer> populationType = new LinkedHashMap<>();

    /**
     * LEGACY JSON (ancien format)
     * - désormais dérivé via cantons * 5
     */
    @JsonProperty("max_slot")
    private int maxSlot = 0;

    // =========================
    // LEGACY (JSON) — à supprimer des states à terme
    // =========================
    private Map<String, Long> resources = new HashMap<>();
    private Map<String, Long> buildings = new HashMap<>();

    // =========================
    // RUNTIME ONLY
    // =========================
    @JsonIgnore
    private ImageIcon ownerFlag;

    @JsonIgnore
    private final List<int[]> borderPixels = new ArrayList<>();

    @JsonIgnore
    private final List<int[]> hoverPixels = new ArrayList<>();

    // =================================================
    // TYPE
    // =================================================
    // dans State.java
    @JsonIgnore
    // dans StateData.java
    public boolean isOcean() {
        if (type == null) return false;
        String s = type.trim().toLowerCase(java.util.Locale.ROOT);
        return "ocean".equals(s) || "lake".equals(s);
    }

    @JsonIgnore
    private static boolean isWaterType(String t) {
        if (t == null) return false;
        String s = t.trim().toLowerCase(java.util.Locale.ROOT);
        return "ocean".equals(s) || "lake".equals(s);
    }

    // =================================================
    // HOVER / OUTLINE (CARTE)
    // =================================================
    public void addHoverPixel(int x, int y) {
        hoverPixels.add(new int[]{x, y});
    }

    public List<int[]> getHoverPixels() {
        return hoverPixels;
    }

    public void addBorderPixel(int x, int y) {
        borderPixels.add(new int[]{x, y});
    }

    public List<int[]> getBorderPixels() {
        return borderPixels;
    }

    // =================================================
    // GETTERS CORE
    // =================================================
    public String getId() { return id; }
    public String getOwner() { return owner; }
    public List<Integer> getCantons() { return cantons == null ? Collections.emptyList() : cantons; }
    public String getType() { return type; }
    public ImageIcon getOwnerFlag() { return ownerFlag; }

    // =================================================
    // ✅ CLAIMS GETTERS
    // =================================================
    @JsonProperty("legitimate_claim")
    public List<String> getLegitimateClaim() {
        return legitimateClaim == null ? Collections.emptyList() : legitimateClaim;
    }

    @JsonProperty("fragile_claim")
    public List<String> getFragileClaim() {
        return fragileClaim == null ? Collections.emptyList() : fragileClaim;
    }

    // =================================================
    // SETTERS CORE
    // =================================================
    public void setId(String id) { this.id = id; }
    public void setOwner(String owner) { this.owner = owner; }
    public void setCantons(List<Integer> cantons) { this.cantons = (cantons != null) ? cantons : new ArrayList<>(); }
    public void setType(String type) { this.type = (type != null) ? type : "land"; }
    public void setOwnerFlag(ImageIcon ownerFlag) { this.ownerFlag = ownerFlag; }

    // =================================================
    // ✅ CLAIMS SETTERS
    // =================================================
    @JsonProperty("legitimate_claim")
    public void setLegitimateClaim(List<String> claims) {
        this.legitimateClaim = (claims != null) ? new ArrayList<>(claims) : new ArrayList<>();
    }

    @JsonProperty("fragile_claim")
    public void setFragileClaim(List<String> claims) {
        this.fragileClaim = (claims != null) ? new ArrayList<>(claims) : new ArrayList<>();
    }

    // =================================================
    // POPULATION / MANPOWER (SAFE)
    // =================================================
    public long getPopulation() { return isOcean() ? 0 : population; }
    public void setPopulation(long population) { this.population = Math.max(0, population); }

    public long getManpower() { return isOcean() ? 0 : manpower; }
    public void setManpower(long manpower) { this.manpower = Math.max(0, manpower); }

    // =================================================
    // ✅ POPULATION TYPES (percent -> absolute)
    // =================================================

    @JsonProperty("population_type")
    public Map<String, Integer> getPopulationType() {
        return (populationType == null) ? Collections.emptyMap() : populationType;
    }

    @JsonProperty("population_type")
    public void setPopulation_type(Map<String, Integer> populationType) {
        this.populationType = (populationType != null) ? new LinkedHashMap<>(populationType) : new LinkedHashMap<>();
    }

    /**
     * Retourne des effectifs absolus par type (somme = population).
     * Clés CANONIQUES:
     * - retired, disabled, employed, unemployed, children
     */
    @JsonIgnore
    public Map<String, Long> getPopulationTypesNormalized() {

        if (isOcean()) return Collections.emptyMap();

        long pop = Math.max(0, getPopulation());
        Map<String, Integer> raw = getPopulationType();

        // canon -> percent
        Map<String, Integer> p = new LinkedHashMap<>();
        p.put("retired", 0);
        p.put("disabled", 0);
        p.put("employed", 0);
        p.put("unemployed", 0);
        p.put("children", 0);

        if (raw != null) {
            for (var e : raw.entrySet()) {
                if (e == null) continue;
                String k = (e.getKey() == null) ? "" : e.getKey();
                int v = (e.getValue() == null) ? 0 : Math.max(0, e.getValue());
                String canon = canonPopKey(k);
                if (canon != null) {
                    p.put(canon, p.getOrDefault(canon, 0) + v);
                }
            }
        }

        int sum = 0;
        for (int v : p.values()) sum += Math.max(0, v);

        // si rien, on met tout en "unemployed" par défaut (safe)
        if (sum <= 0) {
            Map<String, Long> out = new LinkedHashMap<>();
            out.put("retired", 0L);
            out.put("disabled", 0L);
            out.put("employed", 0L);
            out.put("children", 0L);
            out.put("unemployed", pop);
            return out;
        }

        // conversion en absolu (round) + correction pour que somme == pop
        Map<String, Long> out = new LinkedHashMap<>();
        long allocated = 0;

        // ordre stable
        String[] order = {"retired", "disabled", "employed", "children", "unemployed"};
        for (int i = 0; i < order.length; i++) {
            String k = order[i];
            int perc = p.getOrDefault(k, 0);

            long count;
            if (i == order.length - 1) {
                // dernier = remainder => somme parfaite
                count = Math.max(0, pop - allocated);
            } else {
                double r = (double) perc / (double) sum;
                count = Math.round(pop * r);
                if (count < 0) count = 0;
                allocated += count;
                if (allocated > pop) {
                    // clamp
                    long overflow = allocated - pop;
                    count = Math.max(0, count - overflow);
                    allocated = pop;
                }
            }

            out.put(k, count);
        }

        return out;
    }

    @JsonIgnore
    public long getPopulationCount(String canonicalKey) {
        Map<String, Long> m = getPopulationTypesNormalized();
        return m.getOrDefault(canonicalKey, 0L);
    }

    private static String canonPopKey(String raw) {
        if (raw == null) return null;
        String k = normalize(raw);

        // retraités
        if (k.equals("retraites") || k.equals("retraites") || k.equals("retired") || k.equals("retraite") || k.equals("retraité") || k.equals("retraités")) {
            return "retired";
        }

        // handicapés
        if (k.equals("handicapes") || k.equals("handicape") || k.equals("disabled") || k.equals("handicapés") || k.equals("handicapé")) {
            return "disabled";
        }

        // employés
        if (k.equals("employes") || k.equals("employe") || k.equals("employed") || k.equals("employés") || k.equals("employé")) {
            return "employed";
        }

        // sans-emploi
        if (k.equals("sans-emploi") || k.equals("sans_emploi") || k.equals("sansemploi") || k.equals("unemployed") || k.equals("chomage") || k.equals("chomeurs") || k.equals("chomeur")) {
            return "unemployed";
        }

        // enfants
        if (k.equals("enfants") || k.equals("enfant") || k.equals("children") || k.equals("kids")) {
            return "children";
        }

        return null;
    }

    private static String normalize(String s) {
        s = s.trim().toLowerCase(Locale.ROOT);

        // remove accents (simple)
        s = s.replace('é', 'e').replace('è', 'e').replace('ê', 'e').replace('ë', 'e');
        s = s.replace('à', 'a').replace('â', 'a').replace('ä', 'a');
        s = s.replace('î', 'i').replace('ï', 'i');
        s = s.replace('ô', 'o').replace('ö', 'o');
        s = s.replace('ù', 'u').replace('û', 'u').replace('ü', 'u');
        s = s.replace('ç', 'c');

        // normalize separators
        s = s.replace(" ", "");
        return s;
    }

    // =================================================
    // ✅ MAX SLOT (SAFE) — RÈGLE CANTONS*5
    // =================================================
    public int getMaxSlot() {
        if (isOcean()) return 0;

        int cantonCount = getCantons().size();
        if (cantonCount > 0) {
            return cantonCount * SLOTS_PER_CANTON;
        }
        return Math.max(0, maxSlot);
    }

    public void setMaxSlot(int maxSlot) {
        this.maxSlot = Math.max(0, maxSlot);
    }

    // =================================================
    // CENTRE GÉOMÉTRIQUE (CARTE)
    // =================================================
    @JsonIgnore
    public int getCenterX() {
        if (hoverPixels.isEmpty()) return 0;
        long sum = 0;
        for (int[] p : hoverPixels) sum += p[0];
        return (int) (sum / hoverPixels.size());
    }

    @JsonIgnore
    public int getCenterY() {
        if (hoverPixels.isEmpty()) return 0;
        long sum = 0;
        for (int[] p : hoverPixels) sum += p[1];
        return (int) (sum / hoverPixels.size());
    }

    // =================================================
    // RESSOURCES (SAFE) — MIGRATION CANTONS
    // =================================================
    public long getResource(String id) {
        if (isOcean()) return 0;

        if (resources != null && !resources.isEmpty()) {
            return Math.max(0L, resources.getOrDefault(id, 0L));
        }

        if (CantonDistributionService.isLoaded()) {
            return CantonDistributionService.aggregateResourceForState(this, id);
        }

        return 0;
    }

    public void setResource(String id, long value) {
        if (resources == null) resources = new HashMap<>();
        resources.put(id, Math.max(0, value));
    }

    public Map<String, Long> getResources() {
        if (isOcean()) return Collections.emptyMap();

        if (resources != null && !resources.isEmpty()) return resources;

        if (CantonDistributionService.isLoaded()) {
            return CantonDistributionService.aggregateResourcesForState(this);
        }

        return Collections.emptyMap();
    }

    // =================================================
    // BÂTIMENTS (SAFE) — MIGRATION CANTONS
    // =================================================
    public long getBuilding(String id) {
        if (isOcean()) return 0;

        if (buildings != null && !buildings.isEmpty()) {
            return Math.max(0L, buildings.getOrDefault(id, 0L));
        }

        if (CantonDistributionService.isLoaded()) {
            return CantonDistributionService.aggregateBuildingForState(this, id);
        }

        return 0;
    }

    public void setBuilding(String id, long value) {
        if (buildings == null) buildings = new HashMap<>();
        buildings.put(id, Math.max(0, value));
    }

    public Map<String, Long> getBuildings() {
        if (isOcean()) return Collections.emptyMap();

        if (buildings != null && !buildings.isEmpty()) return buildings;

        if (CantonDistributionService.isLoaded()) {
            return CantonDistributionService.aggregateBuildingsForState(this);
        }

        return Collections.emptyMap();
    }

    // =========================
// ✅ COMPAT ALIASES (ancienne API attendue)
// =========================

    /**
     * Alias compat si du code appelle setPopulationTypePercentages(...)
     * Attendu: map de pourcentages (pas absolu).
     *
     * Ex: { "retraités":10, "enfants":10, "sans-emploi":80 }
     */
    public void setPopulationTypePercentages(Map<String, Integer> percents) {
        setPopulation_type(percents);
    }

    /** Alias compat getter (si besoin) */
    public Map<String, Integer> getPopulationTypePercentages() {
        return getPopulationType();
    }

    /** Alias compat: setPopulationType(...) */
    public void setPopulationType(Map<String, Integer> percents) {
        setPopulation_type(percents);
    }

    /** Alias compat: getPopulationType(...) */
    public Map<String, Integer> getPopulationTypeRaw() {
        return getPopulationType();
    }

    /**
     * ✅ Alias compat demandé par du code existant.
     * Retourne les pourcentages "population_type" de façon safe :
     * - jamais null
     * - ocean => empty
     */
    public Map<String, Integer> getPopulationTypePercentagesSafe() {
        if (isOcean()) return java.util.Collections.emptyMap();
        return getPopulationType(); // déjà safe (emptyMap si null)
    }



    @JsonIgnore
    public long getTotalBuildings() {
        if (isOcean()) return 0;
        Map<String, Long> b = getBuildings();
        if (b == null || b.isEmpty()) return 0;
        return b.values().stream().mapToLong(v -> Math.max(0L, v)).sum();
    }
}
