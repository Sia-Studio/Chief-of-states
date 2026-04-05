package fr.example.gui.advisors;

import fr.example.game.country.CountryRuntime;
import fr.example.gui.GuiContext;

import java.util.HashSet;
import java.util.Set;

/**
 * Stockage runtime SIMPLE pour advisors :
 * - persiste par pays dans GuiContext via clés runtime.*
 *
 * Avantage : fonctionne sans toucher save/load.
 * Migration future : déplacer dans CountryRuntime + save.
 */
public final class AdvisorRuntimeAccess {

    private AdvisorRuntimeAccess() {}

    private static String base(CountryRuntime c, int slotIndex) {
        return "runtime." + c.getId() + ".advisor_slot." + slotIndex + ".";
    }

    public static String getId(CountryRuntime c, int slotIndex) {
        if (c == null) return null;
        return GuiContext.get(base(c, slotIndex) + "id");
    }

    public static String getName(CountryRuntime c, int slotIndex) {
        if (c == null) return null;
        return GuiContext.get(base(c, slotIndex) + "name");
    }

    public static String getPortrait(CountryRuntime c, int slotIndex) {
        if (c == null) return null;
        return GuiContext.get(base(c, slotIndex) + "portrait");
    }

    public static void set(CountryRuntime c, int slotIndex, String id, String name, String portrait) {
        if (c == null) return;
        GuiContext.set(base(c, slotIndex) + "id", id);
        GuiContext.set(base(c, slotIndex) + "name", name);
        GuiContext.set(base(c, slotIndex) + "portrait", portrait);
    }

    public static Set<String> getRecruitedIds(CountryRuntime c, int maxSlots) {
        Set<String> out = new HashSet<>();
        if (c == null) return out;

        for (int i = 0; i < maxSlots; i++) {
            String id = getId(c, i);
            if (id != null && !id.isBlank()) out.add(id);
        }
        return out;
    }
}
