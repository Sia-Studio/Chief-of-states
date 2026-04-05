package fr.example.laws.national;

import fr.example.economy.modifier.ModifierContainer;
import fr.example.modifier.ModifierInstance;

import java.util.*;

/**
 * NationalLawContainer — COS WM
 *
 * Identique à NationalSituationContainer, mais préfixe "nl:".
 * - Stocke les lois nationales actives
 * - Push des ModifierInstance dans ModifierContainer
 */
public final class NationalLawContainer {

    private final Map<String, NationalLawData> active =
            new LinkedHashMap<>();

    public boolean isActive(String id) {
        return id != null && active.containsKey(id);
    }

    public List<NationalLawData> getActiveList() {
        return new ArrayList<>(active.values());
    }

    public void add(NationalLawData data, ModifierContainer modifierContainer) {
        if (data == null || data.getId() == null || data.getId().isBlank()) return;
        if (modifierContainer == null) return;

        String lid = data.getId();

        if (active.containsKey(lid)) {
            System.out.println("[NATIONAL_LAWS] Already active: " + lid);
            return;
        }

        active.put(lid, data);

        int created = 0;

        if (data.getModifiers() != null) {
            for (NationalLawModifier m : data.getModifiers()) {

                if (m == null) continue;
                if (m.getKey() == null || m.getKey().isBlank()) continue;

                String key = m.getKey();
                double value = (double) m.getValue();

                // id unique pour pouvoir remove par loi
                String instId = "nl:" + lid + ":" + key;

                ModifierInstance inst =
                        (m.getDays() > 0)
                                ? ModifierInstance.daily(instId, key, value, m.getDays())
                                : ModifierInstance.permanent(instId, key, value);

                modifierContainer.add(inst);
                created++;
            }
        }

        System.out.println("[NATIONAL_LAWS] Added: " + lid + " modifiers=" + created);
    }

    public void remove(String lawId, ModifierContainer modifierContainer) {
        if (lawId == null || lawId.isBlank()) return;
        if (modifierContainer == null) return;

        NationalLawData removed = active.remove(lawId);
        if (removed == null) return;

        String prefix = "nl:" + lawId + ":";

        List<ModifierInstance> all = modifierContainer.getAll();
        if (all != null) {
            all.removeIf(m ->
                    m != null
                            && m.getId() != null
                            && m.getId().startsWith(prefix)
            );
        }

        System.out.println("[NATIONAL_LAWS] Removed: " + lawId);
    }
}