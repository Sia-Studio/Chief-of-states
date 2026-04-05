package fr.example.gui.politics;

import fr.example.conditions.context.PartyContext;
import fr.example.gui.elements.data.GuiDonutDataset;
import fr.example.parties.Party;
import fr.example.parties.PartyRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class PartyDonutProjection {

    private static final int FALLBACK_COLOR = 0xFFCCCCCC;

    private PartyDonutProjection() {}

    public static GuiDonutDataset build(
            PartyContext ctx,
            boolean legalOnly
    ) {
        if (ctx == null) return null;

        Map<String, Integer> source =
                legalOnly
                        ? ctx.getPoliticalForceRaw()
                        : ctx.getPublicSupportRaw();

        if (source == null || source.isEmpty()) {
            return null;
        }

        List<GuiDonutDataset.Slice> slices =
                new ArrayList<>();

        for (var e : source.entrySet()) {

            int value = e.getValue();
            if (value <= 0) continue;

            Party party = PartyRegistry.get(e.getKey());

            int color = party != null
                    ? parseColor(party.getColor())
                    : FALLBACK_COLOR;

            slices.add(
                    new GuiDonutDataset.Slice(
                            e.getKey(),
                            value,
                            color
                    )
            );
        }

        return slices.isEmpty()
                ? null
                : new GuiDonutDataset(slices);
    }

    private static int parseColor(String color) {
        if (color == null || color.isBlank()) {
            return FALLBACK_COLOR;
        }
        return (int) Long.parseLong(
                color.replace("#", ""),
                16
        ) | 0xFF000000;
    }
}
