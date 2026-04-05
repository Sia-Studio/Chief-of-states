package fr.example.gui.laws;

import fr.example.GameContext;
import fr.example.game.country.CountryRuntime;
import fr.example.gui.GuiContext;
import fr.example.laws.national.NationalLawData;
import fr.example.laws.national.NationalLawModifier;

import java.util.List;

public final class NationalLawsGuiController {

    private static final String UNKNOWN_ICON = "textures/laws/unknown_law.png";

    private NationalLawsGuiController() {}

    public static void injectForPlayerCountry() {

        CountryRuntime country = GameContext.getPlayerCountryOrNull();
        if (country == null) return;

        GuiContext.clearPrefix("laws.national_laws.");

        List<NationalLawData> actives = country.getNationalLaws().getActiveList();

        GuiContext.set("laws.national_laws.count", Integer.toString(actives.size()));

        for (int i = 0; i < actives.size(); i++) {
            NationalLawData d = actives.get(i);
            if (d == null) continue;

            String id = safe(d.getId());

            GuiContext.set("laws.national_laws." + i + ".id", id);
            GuiContext.set("laws.national_laws." + i + ".icon", pickIcon(d));

            // ✅ tooltip HOI4-like via YML:
            // name = &id
            // desc = &id_desc
            GuiContext.set("laws.national_laws." + i + ".tooltip", buildTooltip(d));
        }
    }

    private static String pickIcon(NationalLawData d) {
        if (d == null) return UNKNOWN_ICON;
        String icon = d.getIcon();
        if (icon == null || icon.isBlank()) return UNKNOWN_ICON;
        return icon;
    }

    private static String buildTooltip(NationalLawData d) {
        if (d == null) return "";
        String id = safe(d.getId());
        if (id.isBlank()) return "";

        StringBuilder sb = new StringBuilder();

        // titre &id
        sb.append("&").append(id);

        // desc &id_desc (optionnel)
        sb.append("\n").append("&").append(id).append("_desc");

        String mods = buildModsMultiline(d);
        if (!mods.isBlank()) {
            sb.append("\n\n").append(mods);
        }

        return sb.toString();
    }

    private static String buildModsMultiline(NationalLawData d) {
        if (d == null || d.getModifiers() == null || d.getModifiers().isEmpty()) return "";

        StringBuilder sb = new StringBuilder();

        for (NationalLawModifier m : d.getModifiers()) {
            if (m == null) continue;
            if (m.getKey() == null || m.getKey().isBlank()) continue;

            if (sb.length() > 0) sb.append("\n");

            sb.append(m.getKey())
                    .append(" ")
                    .append(formatFloat(m.getValue()))
                    .append(" (")
                    .append(m.getDays() > 0 ? m.getDays() : 0)
                    .append("d)");
        }

        return sb.toString();
    }

    private static String formatFloat(float v) {
        float r = Math.round(v * 100f) / 100f;
        if (Math.abs(r - Math.round(r)) < 0.00001f) return Integer.toString(Math.round(r));
        String s = Float.toString(r);
        if (s.contains(".")) {
            while (s.endsWith("0")) s = s.substring(0, s.length() - 1);
            if (s.endsWith(".")) s = s.substring(0, s.length() - 1);
        }
        return s;
    }

    private static String safe(String s) {
        return (s == null) ? "" : s;
    }
}