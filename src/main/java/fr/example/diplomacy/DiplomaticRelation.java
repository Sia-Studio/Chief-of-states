package fr.example.diplomacy;

public class DiplomaticRelation {

    private final String countryA;
    private final String countryB;

    private RelationType type = RelationType.NEUTRAL;
    private int opinion = 0;

    private boolean atWar;
    private boolean alliance;
    private boolean tradeAgreement;

    public DiplomaticRelation(String a, String b) {
        this.countryA = a;
        this.countryB = b;
    }

    public RelationType getType() {
        return type;
    }

    public void setType(RelationType type) {
        this.type = type != null ? type : RelationType.NEUTRAL;
    }

    public int getOpinion() {
        return opinion;
    }

    public void setOpinion(int opinion) {
        this.opinion = Math.max(-100, Math.min(100, opinion));
    }

    public boolean isAtWar() {
        return atWar;
    }

    public void setAtWar(boolean atWar) {
        this.atWar = atWar;
        if (atWar) {
            setType(RelationType.WAR);
        }
    }

    public boolean isAlliance() {
        return alliance;
    }

    public void setAlliance(boolean alliance) {
        this.alliance = alliance;
        if (alliance) {
            setType(RelationType.ALLY);
        }
    }

    public boolean isTradeAgreement() {
        return tradeAgreement;
    }

    public void setTradeAgreement(boolean tradeAgreement) {
        this.tradeAgreement = tradeAgreement;
    }
}
