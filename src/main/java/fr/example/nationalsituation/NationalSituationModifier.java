package fr.example.nationalsituation;

public final class NationalSituationModifier {

    /** Doit matcher ModifierKeys (ex: MONEY_INCOME, INDUSTRY_OUTPUT, MANPOWER_GAIN...) */
    private String key;

    /** Valeur du modifier (ex: +0.10f, -0.15f, +2f...) */
    private float value;

    /** Durée en jours (optionnel). Si <= 0 => permanent tant que la situation est active */
    private int days;

    public NationalSituationModifier() {}

    public NationalSituationModifier(String key, float value, int days) {
        this.key = key;
        this.value = value;
        this.days = days;
    }

    public String getKey() { return key; }
    public float getValue() { return value; }
    public int getDays() { return days; }

    public void setKey(String key) { this.key = key; }
    public void setValue(float value) { this.value = value; }
    public void setDays(int days) { this.days = days; }
}
