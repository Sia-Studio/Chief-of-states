// file: src/main/java/fr/example/gui/tooltip/DecisionTooltipBuilder.java
package fr.example.gui.tooltip;

import fr.example.decisions.DecisionDef;
import fr.example.effects.Effect;
import fr.example.effects.cost.Cost;
import fr.example.gui.GuiContext;
import fr.example.translations.TranslationManager;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DecisionTooltipBuilder — COS WM
 *
 * ✅ FIX "traduisible":
 * - Cette classe renvoie maintenant un texte DÉJÀ TRADUIT (pas de '&' dans le résultat final).
 * - Les clés utilisées sont résolues via TranslationManager (trAuto) :
 *   - labels: cost / visible / allow / effects / cooldown_days / once / yes / no / unknown...
 *   - titre: decision id (ex: voting_rights)
 *
 * ✅ FIX "tooltip propre":
 * - Plus aucun dump Java (CompositeCost@..., lambda@..., fr.example...)
 * - Conditions/effets non reconnues => "unknown" traduisible
 *
 * ⚠️ GuiContext bindings reset conservés (compat), mais le texte final n’utilise plus @bindings.
 */
public final class DecisionTooltipBuilder {

    private static final Pattern STABILITY_GT =
            Pattern.compile("\\bstability\\s*>\\s*(\\d+)\\b", Pattern.CASE_INSENSITIVE);

    private static final Pattern STABILITY_LE =
            Pattern.compile("\\bstability\\s*<=\\s*(\\d+)\\b", Pattern.CASE_INSENSITIVE);

    private DecisionTooltipBuilder() {}

    public static String build(DecisionDef d) {
        if (d == null) return "";

        // reset bindings utilisés ailleurs (compat)
        GuiContext.set("present_cost", "");
        GuiContext.set("flag_id", "");
        GuiContext.set("event_id", "");
        GuiContext.set("character_id", "");
        GuiContext.set("days_value", "");
        GuiContext.set("once_value", "");

        StringBuilder sb = new StringBuilder();

        // -------------------------
        // TITLE (clé = id décision)
        // -------------------------
        sb.append(trAutoSafe(d.id)).append("\n\n");

        // -------------------------
        // COST
        // -------------------------
        sb.append(trAutoSafe("cost")).append("\n");
        sb.append(buildCostLineTranslated(d.cost)).append("\n\n");

        // -------------------------
        // VISIBLE
        // -------------------------
        sb.append(trAutoSafe("visible")).append("\n");
        String visible = buildVisibleLinesTranslated(d);
        if (!visible.isBlank()) sb.append(visible);
        else sb.append(trAutoSafe("condition_none"));
        sb.append("\n\n");

        // -------------------------
        // ALLOW
        // -------------------------
        sb.append(trAutoSafe("allow")).append("\n");
        String allow = buildAllowLinesTranslated(d);
        if (!allow.isBlank()) sb.append(allow);
        else sb.append(trAutoSafe("condition_none"));
        sb.append("\n\n");

        // -------------------------
        // EFFECTS
        // -------------------------
        sb.append(trAutoSafe("effects")).append("\n");
        String effects = buildEffectsLinesTranslated(d.effects);
        if (!effects.isBlank()) sb.append(effects);
        else sb.append(trAutoSafe("effect_none"));
        sb.append("\n\n");

        // -------------------------
        // COOLDOWN
        // -------------------------
        if (d.cooldownDays > 0) {
            GuiContext.set("days_value", String.valueOf(d.cooldownDays)); // compat
            // On injecte la valeur directement (pas de @binding)
            sb.append(trCooldownDays(d.cooldownDays)).append("\n\n");
        }

        // -------------------------
        // ONCE
        // -------------------------
        GuiContext.set("once_value", d.once ? "yes" : "no"); // compat
        sb.append(trAutoSafe("once")).append(": ")
                .append(d.once ? trAutoSafe("yes") : trAutoSafe("no"))
                .append("\n");

        return sb.toString().trim();
    }

    // =================================================
    // COST (translated, no Java dumps)
    // =================================================
    private static String buildCostLineTranslated(Cost cost) {
        String present = safeHumanCost(cost);
        GuiContext.set("present_cost", present); // compat
        return present;
    }

    private static String safeHumanCost(Cost cost) {
        if (cost == null) return "0";

        // 1) try common getters via reflection (string/int/long)
        String v =
                tryExtractString(cost, "getPresentable", "getDisplay", "getLabel", "getValue", "getAmount");
        if (isCleanHumanString(v)) return v.trim();

        // 2) last resort: toString but only if it doesn't look like a Java dump
        String s = String.valueOf(cost);
        if (isCleanHumanString(s)) return s.trim();

        // 3) fallback
        return "0";
    }

    private static boolean isCleanHumanString(String s) {
        if (s == null) return false;
        String t = s.trim();
        if (t.isEmpty()) return false;

        // reject typical Java dumps
        if (t.contains("fr.example.")) return false;
        if (t.contains("lambda")) return false;
        if (t.matches(".*@\\p{XDigit}{4,}.*")) return false; // CompositeCost@3d03f3b2
        if (t.contains("$$Lambda$")) return false;
        return true;
    }

    // =================================================
    // VISIBLE / ALLOW (translated)
    // =================================================
    private static String buildVisibleLinesTranslated(DecisionDef d) {
        if (d == null || d.visible == null) return "";

        String raw = String.valueOf(d.visible);

        // Exemple: has_country_flag = universal_suffrage
        if (raw.contains("has_country_flag") && raw.contains("universal_suffrage")) {
            GuiContext.set("flag_id", "universal_suffrage"); // compat
            return trAutoSafe("has_country_flag") + " : " + trAutoSafe("universal_suffrage");
        }

        // Si pas reconnu => unknown (traduisible)
        return trAutoSafe("condition_unknown");
    }

    private static String buildAllowLinesTranslated(DecisionDef d) {
        if (d == null || d.allow == null) return "";

        String raw = String.valueOf(d.allow);

        // stability > 45
        Matcher gt = STABILITY_GT.matcher(raw);
        if (gt.find()) {
            String v = gt.group(1);
            return trAutoSafe("stability") + " " + trAutoSafe("op_gt") + " " + v;
        }

        // stability <= 45
        Matcher le = STABILITY_LE.matcher(raw);
        if (le.find()) {
            String v = le.group(1);
            return trAutoSafe("stability") + " " + trAutoSafe("op_le") + " " + v;
        }

        return trAutoSafe("condition_unknown");
    }

    // =================================================
    // EFFECTS (translated, no Java dumps)
    // =================================================
    private static String buildEffectsLinesTranslated(List<Effect> effects) {
        if (effects == null || effects.isEmpty()) return "";

        StringBuilder sb = new StringBuilder();

        for (Effect e : effects) {
            if (e == null) continue;

            // trigger_event
            String eventId = tryExtractString(e,
                    "getEventId", "getEvent", "eventId", "event", "id");

            if (looksLikeTriggerEvent(e) && eventId != null && !eventId.isBlank()) {
                eventId = eventId.trim();
                GuiContext.set("event_id", eventId); // compat

                sb.append(trAutoSafe("trigger_event"))
                        .append(" : ")
                        .append(trAutoSafe(eventId))
                        .append("\n");
                continue;
            }

            // set_prime_minister
            String charId = tryExtractString(e,
                    "getCharacterId", "getPrimeMinisterId", "getTargetId",
                    "characterId", "primeMinisterId", "targetId", "id");

            if (looksLikeSetPrimeMinister(e) && charId != null && !charId.isBlank()) {
                charId = charId.trim();
                GuiContext.set("character_id", charId); // compat

                sb.append(trAutoSafe("set_prime_minister"))
                        .append(" : ")
                        .append(trAutoSafe(charId))
                        .append("\n");
                continue;
            }

            // fallback traduisible
            sb.append(trAutoSafe("effect_unknown")).append("\n");
        }

        return sb.toString().trim();
    }

    // =================================================
    // cooldown days line (translated with value)
    // =================================================
    private static String trCooldownDays(int days) {
        // clé recommandée: cooldown_days (ex: "Cooldown: {days} days" / "Recharge : {days} jours")
        String base = trAutoSafe("cooldown_days");
        // support simple: remplace "{days}" s'il existe, sinon append
        if (base.contains("{days}")) return base.replace("{days}", String.valueOf(days));
        return base + " " + days;
    }

    // =================================================
    // heuristiques "type effect" (sans imports concrets)
    // =================================================
    private static boolean looksLikeTriggerEvent(Effect e) {
        String n = e.getClass().getSimpleName().toLowerCase();
        return n.contains("triggerevent") || n.contains("trigger_event") || n.contains("eventeffect");
    }

    private static boolean looksLikeSetPrimeMinister(Effect e) {
        String n = e.getClass().getSimpleName().toLowerCase();
        return n.contains("primeminister") || n.contains("setprimeminister") || n.contains("set_prime_minister");
    }

    // =================================================
    // Translation helper (safe)
    // =================================================
    private static String trAutoSafe(String keyOrText) {
        if (keyOrText == null) return "";
        String s = keyOrText.trim();
        if (s.isEmpty()) return "";
        try {
            String tr = TranslationManager.trAuto(s);
            if (tr == null || tr.isBlank()) return s;
            return tr;
        } catch (Exception ignored) {
            return s;
        }
    }

    // =================================================
    // reflection helpers (safe)
    // =================================================
    private static String tryExtractString(Object o, String... names) {
        if (o == null || names == null) return null;

        for (String name : names) {

            // try method with no args
            try {
                Method m = o.getClass().getMethod(name);
                Object v = m.invoke(o);
                if (v != null) return String.valueOf(v);
            } catch (Exception ignored) {}

            // try field
            try {
                Field f = o.getClass().getDeclaredField(name);
                f.setAccessible(true);
                Object v = f.get(o);
                if (v != null) return String.valueOf(v);
            } catch (Exception ignored) {}
        }

        return null;
    }
}
