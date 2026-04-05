// file: src/main/java/fr/example/gui/tooltip/EventOptionTooltipBuilder.java
package fr.example.gui.tooltip;

import fr.example.effects.Effect;
import fr.example.events.EventOption;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Locale;

/**
 * EventOptionTooltipBuilder — COS WM
 *
 * Retourne un texte BRUT contenant des:
 * - labels "&key" (traduction dans GuiTooltip)
 * - valeurs "finales" (ex: +50, ESK, state_1451)
 *
 * ⚠️ Pas besoin d'inventer de nouvelles méthodes TranslationManager.
 * La traduction est gérée par GuiTooltip.
 */
public final class EventOptionTooltipBuilder {

    private EventOptionTooltipBuilder() {}

    public static String build(EventOption opt) {
        if (opt == null) return "";

        StringBuilder sb = new StringBuilder();

        // -------------------------
        // TITLE (name de l'option)
        // -------------------------
        // Si opt.getName() est une clé (ex: "event.test_event.ok") -> GuiTooltip fera trAuto
        // Si c'est un texte brut ("OK") -> affiché tel quel.
        String name = safe(opt.getName()).trim();
        if (!name.isEmpty()) {
            sb.append(name).append("\n\n");
        }

        // -------------------------
        // EFFECTS
        // -------------------------
        List<Effect> effects = opt.getEffects();
        if (effects == null || effects.isEmpty()) {
            sb.append("&effects").append("\n");
            sb.append("&none");
            return sb.toString().trim();
        }

        sb.append("&effects").append("\n");

        for (Effect e : effects) {
            if (e == null) continue;
            String line = describeEffect(e);
            if (line == null || line.isBlank()) continue;
            sb.append("- ").append(line).append("\n");
        }

        return sb.toString().trim();
    }

    // =================================================
    // Describe known effects (heuristics + reflection safe)
    // =================================================
    private static String describeEffect(Effect e) {

        String simple = e.getClass().getSimpleName().toLowerCase(Locale.ROOT);

        // 1) TriggerEventEffect
        if (simple.contains("triggerevent") || simple.contains("trigger_event") || simple.contains("eventeffect")) {
            String eventId = tryExtractString(e, "getEventId", "getEvent", "eventId", "event", "id");
            if (!safe(eventId).isBlank()) {
                return "&trigger_event" + " : " + eventId.trim();
            }
            return "&trigger_event";
        }

        // 2) PoliticalValueEffect (stability / influence etc.)
        // -> on essaie d'extraire "type" et "value/delta"
        if (simple.contains("politicalvalue") || simple.contains("political")) {

            String type = tryExtractString(e, "getType", "type", "stat", "key");
            Double dv = tryExtractDouble(e, "getValue", "getDelta", "value", "delta", "amount");

            if (!safe(type).isBlank() && dv != null) {
                // type peut être "STABILITY" ou "stability"
                String t = type.trim().toLowerCase(Locale.ROOT);

                // labels attendus côté YML : add_stability / add_influence / add_legitimacy / add_admin_points ...
                String labelKey = "add_" + t;
                return "&" + labelKey + " : " + formatSignedSmart(dv);
            }

            // fallback minimal
            if (dv != null) {
                return "&political_effect" + " : " + formatSignedSmart(dv);
            }
        }

        // 3) SetPrimeMinisterEffect / SetPresidentEffect etc.
        if (simple.contains("prime") && simple.contains("minister")) {
            String id = tryExtractString(e, "getCharacterId", "characterId", "id", "targetId");
            if (!safe(id).isBlank()) return "&set_prime_minister" + " : " + id.trim();
            return "&set_prime_minister";
        }

        if (simple.contains("president")) {
            String id = tryExtractString(e, "getCharacterId", "characterId", "id", "targetId");
            if (!safe(id).isBlank()) return "&set_president" + " : " + id.trim();
            return "&set_president";
        }

        // 4) SetOwner (state -> owner)
        if (simple.contains("setowner") || simple.contains("set_owner")) {
            String stateId = tryExtractString(e, "getStateId", "stateId", "state", "id");
            String countryId = tryExtractString(e, "getCountryId", "getOwner", "countryId", "owner", "tag");
            if (!safe(stateId).isBlank() && !safe(countryId).isBlank()) {
                return "&set_owner" + " : " + stateId.trim() + " -> " + countryId.trim();
            }
            return "&set_owner";
        }

        // fallback
        return String.valueOf(e);
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    private static String formatSignedSmart(double v) {
        // tes effets loggent souvent des doubles (-5.0). On affiche propre.
        if (Math.abs(v - Math.round(v)) < 0.0001) {
            long n = Math.round(v);
            return (n >= 0 ? "+" : "") + n;
        }
        return (v >= 0 ? "+" : "") + v;
    }

    // =================================================
    // reflection helpers (safe)
    // =================================================
    private static String tryExtractString(Object o, String... names) {
        if (o == null || names == null) return null;

        for (String name : names) {
            // method
            try {
                Method m = o.getClass().getMethod(name);
                Object v = m.invoke(o);
                if (v != null) return String.valueOf(v);
            } catch (Exception ignored) {}

            // field
            try {
                Field f = o.getClass().getDeclaredField(name);
                f.setAccessible(true);
                Object v = f.get(o);
                if (v != null) return String.valueOf(v);
            } catch (Exception ignored) {}
        }

        return null;
    }

    private static Double tryExtractDouble(Object o, String... names) {
        String s = tryExtractString(o, names);
        if (s == null) return null;
        try {
            return Double.parseDouble(s.trim());
        } catch (Exception ignored) {
            return null;
        }
    }
}
