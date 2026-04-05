// file: src/main/java/fr/example/army/Brigade.java
package fr.example.army;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Brigade {

    private BrigadeType type;

    // ✅ HOI4-like: manpower (current)
    private int manpower;

    // ✅ optional: maximum manpower (if not provided => inferred)
    private int manpowerMax;

    public Brigade() {}

    public Brigade(BrigadeType type, int manpower) {
        this.type = type;
        setStrength(manpower); // compat
    }

    public BrigadeType getType() { return type; }
    public int getManpower() { return manpower; }
    public int getManpowerMax() { return manpowerMax; }

    public void setType(BrigadeType type) { this.type = type; }

    // ✅ Backward compat: JSON "strength" == manpower
    @JsonProperty("strength")
    public void setStrength(int manpower) {
        this.manpower = Math.max(0, manpower);
        if (manpowerMax <= 0) manpowerMax = Math.max(1, this.manpower);
    }

    // ✅ Backward compat: old UI code expects getStrength()
    public int getStrength() {
        return manpower;
    }

    @JsonProperty("manpowerMax")
    public void setManpowerMax(int v) {
        this.manpowerMax = Math.max(1, v);
        if (manpower > manpowerMax) manpower = manpowerMax;
    }

    public int getStrengthPercent() {
        if (manpowerMax <= 0) return 0;
        return Math.round((manpower / (float) manpowerMax) * 100f);
    }

    public int getCombatPower() {

        int basePower = switch (type) {
            case INFANTRY -> 10;
            case MOTORIZED_INFANTRY -> 14;
            case CAVALRY -> 12;
            case ARTILLERY -> 22;
            case TANK -> 35;
            case HELICOPTER -> 40;
        };

        float mul = getStrengthPercent() / 100f;
        return Math.round(basePower * mul);
    }

    @Override
    public String toString() {
        return "Brigade{" +
                "type=" + type +
                ", manpower=" + manpower +
                ", manpowerMax=" + manpowerMax +
                '}';
    }
}