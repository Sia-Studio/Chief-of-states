package fr.example.traits;

import fr.example.ministry.MinistryType;
import fr.example.modifier.ModifierKeyMode;

import java.util.*;

public final class TraitDefinition {

    private final String id;
    private String description;
    private String icon;

    // add/mul
    private final Map<TraitModifierKey, Double> modifiers = new HashMap<>();
    private final EnumMap<MinistryType, Map<TraitModifierKey, Double>> ministryModifiers =
            new EnumMap<>(MinistryType.class);

    // ✅ Option A : opposites = liste d'ids
    private final Set<String> opposites = new HashSet<>();

    public TraitDefinition(String id) {
        this.id = id;
    }

    public String getId() { return id; }

    public String getDescription() { return description; }
    public TraitDefinition setDescription(String description) { this.description = description; return this; }

    public String getIcon() { return icon; }
    public TraitDefinition setIcon(String icon) { this.icon = icon; return this; }

    // =================================================
    // MODIFIERS (general)
    // =================================================
    public void addModifier(String baseKey, ModifierKeyMode mode, double value) {
        if (baseKey == null || baseKey.isBlank() || mode == null) return;
        modifiers.put(new TraitModifierKey(baseKey, mode), value);
    }

    public Map<TraitModifierKey, Double> getModifiers() {
        return Collections.unmodifiableMap(modifiers);
    }

    // =================================================
    // MODIFIERS (ministry-typed)
    // =================================================
    public void addMinistryModifier(MinistryType type, String baseKey, ModifierKeyMode mode, double value) {
        if (type == null) return;
        if (baseKey == null || baseKey.isBlank() || mode == null) return;
        ministryModifiers
                .computeIfAbsent(type, t -> new HashMap<>())
                .put(new TraitModifierKey(baseKey, mode), value);
    }

    public Map<TraitModifierKey, Double> getModifiersForMinistry(MinistryType type) {
        if (type == null) return Map.of();
        Map<TraitModifierKey, Double> m = ministryModifiers.get(type);
        return m == null ? Map.of() : Collections.unmodifiableMap(m);
    }

    // =================================================
    // OPPOSITES (Option A)
    // =================================================
    public void addOpposite(String traitId) {
        if (traitId == null || traitId.isBlank()) return;
        opposites.add(traitId);
    }

    public Set<String> getOpposites() {
        return Collections.unmodifiableSet(opposites);
    }

    public boolean isOppositeOf(String otherTraitId) {
        if (otherTraitId == null) return false;
        return opposites.contains(otherTraitId);
    }
}
