// file: src/main/java/fr/example/economy/resource/ResourceDefinition.java
package fr.example.economy.resource;

public class ResourceDefinition {

    private String id;
    private long defaultValue;

    private long cost = 0;
    private String icon;

    // ✅ NEW
    private String category;

    public ResourceDefinition() {}

    public String getId() { return id; }
    public long getDefaultValue() { return defaultValue; }
    public long getCost() { return cost; }
    public String getIcon() { return icon; }

    // ✅ NEW
    public String getCategory() { return category; }

    // setters (Jackson)
    public void setId(String id) { this.id = (id == null) ? null : id.trim(); }
    public void setDefaultValue(long defaultValue) { this.defaultValue = Math.max(0L, defaultValue); }
    public void setCost(long cost) { this.cost = Math.max(0L, cost); }
    public void setIcon(String icon) { this.icon = (icon == null) ? null : icon.trim(); }

    // ✅ NEW
    public void setCategory(String category) {
        if (category == null) { this.category = null; return; }
        String c = category.trim();
        this.category = c.isBlank() ? null : c;
    }
}