package fr.example.ministry;

import fr.example.characters.CharacterData;
import fr.example.game.country.CountryRuntime;

public final class MinistryService {

    private MinistryService() {}

    public static MinistryCabinet getCabinet(CountryRuntime country) {
        MinistryCabinet cabinet = country.getMinistryCabinet();
        if (cabinet == null) {
            cabinet = new MinistryCabinet();
            country.setMinistryCabinet(cabinet);
        }
        return cabinet;
    }

    public static void assign(
            CountryRuntime country,
            MinistryType ministry,
            CharacterData advisor
    ) {
        if (country == null || ministry == null || advisor == null) return;

        MinistryCabinet cabinet = getCabinet(country);

        // retire old occupant modifiers
        CharacterData old = cabinet.getSlot(ministry).getAdvisor();
        if (old != null) {
            MinistryTraitModifierService.onClear(country, ministry, old);
        }

        // ensure 1 advisor only in one ministry
        cabinet.clearAdvisor(advisor);

        // set
        cabinet.getSlot(ministry).setAdvisor(advisor);

        // ✅ DEBUG : prouve que le perso a bien des traits
        System.out.println("[MINISTRY][ASSIGN][DEBUG] advisor="
                + advisor.getId() + " traits=" + advisor.getTraits());

        // apply new
        MinistryTraitModifierService.onAssign(country, ministry, advisor);
    }

    public static void clear(
            CountryRuntime country,
            MinistryType ministry
    ) {
        if (country == null || ministry == null) return;

        MinistryCabinet cabinet = getCabinet(country);

        CharacterData old = cabinet.getSlot(ministry).getAdvisor();
        if (old != null) {
            MinistryTraitModifierService.onClear(country, ministry, old);
        }

        cabinet.getSlot(ministry).clear();
    }
}
