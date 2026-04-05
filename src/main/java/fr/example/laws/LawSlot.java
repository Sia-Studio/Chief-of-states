// file: src/main/java/fr/example/laws/LawSlot.java
package fr.example.laws;

import fr.example.conditions.ConditionContext;
import fr.example.conditions.context.ConditionEvaluator;
import fr.example.conditions.context.PartyContext;

import java.util.ArrayList;
import java.util.List;

public class LawSlot {

    private final String slotId;
    private final List<Law> laws = new ArrayList<>();

    // 🔹 ID de la loi par défaut (défini par le JSON du slot)
    private String defaultLawId;

    private static final String UNKNOWN_LAW_ICON =
            "textures/laws/unknown_law.png";

    public LawSlot(String slotId) {
        this.slotId = slotId;
    }

    public String getSlotId() {
        return slotId;
    }

    public String getId() {
        return slotId;
    }

    public List<Law> getLaws() {
        return laws;
    }

    public void setDefaultLawId(String id) {
        this.defaultLawId = id;
    }

    public String getDefaultLawId() {
        return defaultLawId;
    }

    public String getDisplayIcon() {
        return UNKNOWN_LAW_ICON;
    }

    public void addLaw(Law law) {
        laws.add(law);
    }

    // =================================================
    // DEFAULT RESOLUTION (retourne une loi, ne stocke rien)
    // =================================================
    public Law resolveDefaultLaw(
            ConditionContext ctx,
            PartyContext parties,
            ConditionEvaluator evaluator
    ) {

        if (defaultLawId != null) {
            for (Law law : laws) {
                if (law != null
                        && defaultLawId.equals(law.getId())
                        && law.conditionsMatch(ctx, parties, evaluator)) {
                    return law;
                }
            }
        }

        for (Law law : laws) {
            if (law != null
                    && law.isDefaultYes()
                    && law.conditionsMatch(ctx, parties, evaluator)) {
                return law;
            }
        }

        for (Law law : laws) {
            if (law != null && law.conditionsMatch(ctx, parties, evaluator)) {
                return law;
            }
        }

        if (!laws.isEmpty()) {
            return laws.get(0);
        }

        return null;
    }

    public Law findLawById(String lawId) {
        if (lawId == null || lawId.isBlank()) return null;
        for (Law law : laws) {
            if (law != null && lawId.equalsIgnoreCase(law.getId())) {
                return law;
            }
        }
        return null;
    }
}