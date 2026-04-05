package fr.example.laws.national;

import java.util.ArrayList;
import java.util.List;

public final class NationalLawData {

    private String id;
    private String icon;
    private List<NationalLawModifier> modifiers = new ArrayList<>();

    public NationalLawData() {}

    public NationalLawData(String id, String icon, List<NationalLawModifier> modifiers) {
        this.id = id;
        this.icon = icon;
        if (modifiers != null) this.modifiers = modifiers;
    }

    public String getId() { return id; }
    public String getIcon() { return icon; }
    public List<NationalLawModifier> getModifiers() { return modifiers; }

    public void setId(String id) { this.id = id; }
    public void setIcon(String icon) { this.icon = icon; }
    public void setModifiers(List<NationalLawModifier> modifiers) {
        this.modifiers = (modifiers == null) ? new ArrayList<>() : modifiers;
    }
}