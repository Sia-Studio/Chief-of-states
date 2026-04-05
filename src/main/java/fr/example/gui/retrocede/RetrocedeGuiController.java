package fr.example.gui.retrocede;

import fr.example.gui.GuiContext;
import fr.example.map.State;
import fr.example.map.country.CountryData;
import fr.example.map.country.CountryService;

import java.util.*;

public final class RetrocedeGuiController {

    private static final String FLAG_FALLBACK_PREFIX = "textures/flags/DRP_";
    private static final String FLAG_FALLBACK_SUFFIX = ".png";

    private RetrocedeGuiController() {}

    public static void onOpen(State state) {

        if (state == null || state.isOcean()) {
            clear();
            return;
        }

        String ownerId = state.getOwner();
        CountryData owner = (ownerId == null || ownerId.isBlank()) ? null : CountryService.getById(ownerId);

        String ownerName = (owner != null && owner.getName() != null && !owner.getName().isBlank())
                ? owner.getName()
                : safe(ownerId);

        GuiContext.set("retrocede.state_id", safe(state.getId()));
        GuiContext.set("retrocede.owner_id", safe(ownerId));
        GuiContext.set("retrocede.owner_name", ownerName);

        // eligible = legitimate claims != owner
        LinkedHashSet<String> uniq = new LinkedHashSet<>();
        List<String> claims = state.getLegitimateClaim();
        if (claims != null) {
            for (String c : claims) {
                if (c == null || c.isBlank()) continue;
                String id = c.trim();
                if (ownerId != null && id.equalsIgnoreCase(ownerId)) continue;
                uniq.add(id);
            }
        }

        List<String> list = new ArrayList<>(uniq);

        GuiContext.set("retrocede.eligible.count", String.valueOf(list.size()));

        for (int i = 0; i < list.size(); i++) {
            String cid = list.get(i);

            CountryData cd = CountryService.getById(cid);

            String name = (cd != null && cd.getName() != null && !cd.getName().isBlank())
                    ? cd.getName()
                    : cid;

            String flag = (cd != null && cd.getFlagPath() != null && !cd.getFlagPath().isBlank())
                    ? cd.getFlagPath()
                    : (FLAG_FALLBACK_PREFIX + cid + FLAG_FALLBACK_SUFFIX);

            GuiContext.set("retrocede.eligible." + i + ".id", cid);
            GuiContext.set("retrocede.eligible." + i + ".name", name);
            GuiContext.set("retrocede.eligible." + i + ".flag", flag);
        }
    }

    public static void clear() {
        GuiContext.set("retrocede.state_id", "");
        GuiContext.set("retrocede.owner_id", "");
        GuiContext.set("retrocede.owner_name", "");
        GuiContext.set("retrocede.eligible.count", "0");
    }

    private static String safe(String s) {
        return (s == null) ? "" : s;
    }
}
