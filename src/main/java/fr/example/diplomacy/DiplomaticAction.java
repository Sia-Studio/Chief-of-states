package fr.example.diplomacy;

public class DiplomaticAction {

    private final String id;
    private final String label;
    private final String requiresRelation;
    private final int opinionMin;

    public DiplomaticAction(
            String id,
            String label,
            String requiresRelation,
            int opinionMin
    ) {
        this.id = id;
        this.label = label;
        this.requiresRelation = requiresRelation;
        this.opinionMin = opinionMin;
    }

    public String getId() {
        return id;
    }

    public String getLabel() {
        return label;
    }

    public String getRequiresRelation() {
        return requiresRelation;
    }

    public int getOpinionMin() {
        return opinionMin;
    }
}
