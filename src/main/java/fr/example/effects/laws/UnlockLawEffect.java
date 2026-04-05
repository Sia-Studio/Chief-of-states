// file: src/main/java/fr/example/effects/laws/UnlockLawEffect.java
package fr.example.effects.laws;

import fr.example.GameContext;
import fr.example.effects.Effect;
import fr.example.effects.EffectContext;

import java.util.Locale;

/**
 * UnlockLawEffect — débloque une loi (rendre la loi sélectionnable via conditions).
 *
 * Stockage: GameContext FLAGS
 * - "law.unlocked.<slotId>.<lawId>" = true
 *
 * Exemple:
 * unlock_law = "representation:monarchy"
 * -> flag "law.unlocked.representation.monarchy" = true
 */
public final class UnlockLawEffect implements Effect {

    private final String slotId;
    private final String lawId;

    public UnlockLawEffect(String slotId, String lawId) {
        this.slotId = normalize(slotId);
        this.lawId = normalize(lawId);
    }

    @Override
    public void apply(EffectContext ctx) {

        if (slotId == null || slotId.isBlank()
                || lawId == null || lawId.isBlank()) {
            System.err.println("[EFFECT][UNLOCK_LAW] invalid slotId/lawId");
            return;
        }

        String flag = buildFlag(slotId, lawId);
        GameContext.setFlag(flag, true);

        System.out.println("[EFFECT][UNLOCK_LAW] " + flag + "=true");
    }

    public static String buildFlag(String slotId, String lawId) {
        return "law.unlocked." + normalize(slotId) + "." + normalize(lawId);
    }

    private static String normalize(String s) {
        if (s == null) return null;
        String t = s.trim();
        if (t.isEmpty()) return null;

        // strip quotes
        if (t.length() >= 2) {
            if ((t.startsWith("\"") && t.endsWith("\"")) || (t.startsWith("'") && t.endsWith("'"))) {
                t = t.substring(1, t.length() - 1).trim();
            }
        }

        t = t.toLowerCase(Locale.ROOT);
        t = t.replace('-', '_').replace(' ', '_');
        return t;
    }
}