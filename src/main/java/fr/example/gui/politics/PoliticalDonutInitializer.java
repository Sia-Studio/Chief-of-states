package fr.example.gui.politics;

import fr.example.GameContext;
import fr.example.conditions.context.PartyContext;
import fr.example.gui.GuiContext;
import fr.example.gui.elements.data.GuiDonutDataset;
import fr.example.parties.Party;
import fr.example.parties.PartyRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class PoliticalDonutInitializer {

    private PoliticalDonutInitializer() {}

    public static void init() {

        if (GameContext.getPlayerCountryOrNull() == null) return;

        PartyContext ctx =
                GameContext.getPlayerCountry().getPartyContext();

        if (ctx == null) return;

        // =================================================
        // PUBLIC SUPPORT (TOUS)
        // =================================================
        GuiContext.setDataset(
                "public_support_donut",
                buildDataset(ctx.getPublicSupportRaw())
        );

        // =================================================
        // POLITICAL FORCE (LÉGAUX)
        // =================================================
        GuiContext.setDataset(
                "political_force_donut",
                buildDataset(ctx.getPoliticalForceRaw())
        );
    }

    private static GuiDonutDataset buildDataset(
            Map<String, Integer> values
    ) {
        List<GuiDonutDataset.Slice> slices =
                new ArrayList<>();

        for (var e : values.entrySet()) {

            Party party = PartyRegistry.get(e.getKey());
            if (party == null) continue;

            int color =
                    Integer.parseUnsignedInt(
                            party.getColor().substring(1),
                            16
                    ) | 0xFF000000;

            slices.add(
                    new GuiDonutDataset.Slice(
                            party.getId(),
                            e.getValue(),
                            color
                    )
            );
        }

        return new GuiDonutDataset(slices);
    }
}
