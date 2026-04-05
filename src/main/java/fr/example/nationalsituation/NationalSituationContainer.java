package fr.example.nationalsituation;

import fr.example.economy.modifier.ModifierContainer;
import fr.example.modifier.ModifierInstance;

import java.util.*;

/**
 * NationalSituationContainer — COS WM
 *
 * - Stocke les situations actives
 * - Crée des ModifierInstance et les push dans ModifierContainer
 * - Remove : via container.getAll().removeIf(...) (pas de container.remove(...) requis)
 *
 * IMPORTANT :
 * - On génère des ids "ns:<situationId>:<key>" pour pouvoir supprimer proprement.
 */
public final class NationalSituationContainer {

    private final Map<String, NationalSituationData> active =
            new LinkedHashMap<>();

    public boolean isActive(String id) {
        return id != null && active.containsKey(id);
    }

    public List<NationalSituationData> getActiveList() {
        return new ArrayList<>(active.values());
    }

    public void add(NationalSituationData data, ModifierContainer modifierContainer) {
        if (data == null || data.getId() == null || data.getId().isBlank()) return;
        if (modifierContainer == null) return;

        String sid = data.getId();

        if (active.containsKey(sid)) {
            System.out.println("[NATIONAL_SITUATION] Already active: " + sid);
            return;
        }

        active.put(sid, data);

        int created = 0;

        if (data.getModifiers() != null) {
            for (NationalSituationModifier m : data.getModifiers()) {

                if (m == null) continue;
                if (m.getKey() == null || m.getKey().isBlank()) continue;

                String key = m.getKey();
                double value = (double) m.getValue();

                // id unique pour pouvoir remove par situation
                String instId = "ns:" + sid + ":" + key;

                ModifierInstance inst =
                        (m.getDays() > 0)
                                ? ModifierInstance.daily(instId, key, value, m.getDays())
                                : ModifierInstance.permanent(instId, key, value);

                modifierContainer.add(inst);
                created++;
            }
        }

        System.out.println("[NATIONAL_SITUATION] Added: " + sid + " modifiers=" + created);
    }

    public void remove(String situationId, ModifierContainer modifierContainer) {
        if (situationId == null || situationId.isBlank()) return;
        if (modifierContainer == null) return;

        NationalSituationData removed = active.remove(situationId);
        if (removed == null) return;

        // Retire toutes les instances attachées à cette situation
        String prefix = "ns:" + situationId + ":";

        List<ModifierInstance> all = modifierContainer.getAll();
        if (all != null) {
            all.removeIf(m ->
                    m != null
                            && m.getId() != null
                            && m.getId().startsWith(prefix)
            );
        }

        System.out.println("[NATIONAL_SITUATION] Removed: " + situationId);
    }
}
