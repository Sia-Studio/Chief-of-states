package fr.example.ministry;

import fr.example.characters.CharacterData;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * Cabinet = tous les ministères d’un pays (1 slot par ministère).
 */
public final class MinistryCabinet {

    private final EnumMap<MinistryType, MinistrySlot> slots =
            new EnumMap<>(MinistryType.class);

    public MinistryCabinet() {
        for (MinistryType t : MinistryType.values()) {
            slots.put(t, new MinistrySlot(t));
        }
    }

    public MinistrySlot getSlot(MinistryType type) {
        return slots.get(type);
    }

    public Map<MinistryType, MinistrySlot> getAllSlotsView() {
        return Collections.unmodifiableMap(slots);
    }

    public boolean isOccupied(MinistryType type) {
        MinistrySlot s = slots.get(type);
        return s != null && !s.isEmpty();
    }

    public MinistryType findMinistryOf(CharacterData advisor) {
        if (advisor == null) return null;
        for (Map.Entry<MinistryType, MinistrySlot> e : slots.entrySet()) {
            if (e.getValue().getAdvisor() == advisor) {
                return e.getKey();
            }
        }
        return null;
    }

    public void clearAdvisor(CharacterData advisor) {
        MinistryType t = findMinistryOf(advisor);
        if (t != null) slots.get(t).clear();
    }
}
