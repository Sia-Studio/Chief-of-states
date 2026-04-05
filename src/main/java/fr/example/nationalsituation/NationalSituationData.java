package fr.example.nationalsituation;

import java.util.ArrayList;
import java.util.List;

public final class NationalSituationData {

    private String id;
    private String name;
    private String desc;
    private String icon;

    private List<NationalSituationModifier> modifiers = new ArrayList<>();

    public NationalSituationData() {}

    public NationalSituationData(
            String id,
            String name,
            String desc,
            String icon,
            List<NationalSituationModifier> modifiers
    ) {
        this.id = id;
        this.name = name;
        this.desc = desc;
        this.icon = icon;
        if (modifiers != null) this.modifiers = modifiers;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getDesc() { return desc; }
    public String getIcon() { return icon; }
    public List<NationalSituationModifier> getModifiers() { return modifiers; }

    public void setId(String id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setDesc(String desc) { this.desc = desc; }
    public void setIcon(String icon) { this.icon = icon; }
    public void setModifiers(List<NationalSituationModifier> modifiers) {
        this.modifiers = (modifiers == null) ? new ArrayList<>() : modifiers;
    }
}
