package fr.example.jobs;

public final class JobDefinition {

    private String id;
    private int percentageSalary;
    private SocialClass socialClass = SocialClass.INFERIOR_CLASS;

    public JobDefinition() {}

    public JobDefinition(String id, int percentageSalary, SocialClass socialClass) {
        this.id = id;
        this.percentageSalary = Math.max(0, percentageSalary);
        this.socialClass = (socialClass == null) ? SocialClass.INFERIOR_CLASS : socialClass;
    }

    public String getId() { return id; }
    public int getPercentageSalary() { return percentageSalary; }
    public SocialClass getSocialClass() { return socialClass; }

    public void setId(String id) { this.id = id; }
    public void setPercentageSalary(int percentageSalary) { this.percentageSalary = Math.max(0, percentageSalary); }

    // Jackson snake_case
    public void setPercentage_salary(int v) { setPercentageSalary(v); }

    public void setSocialClass(SocialClass socialClass) {
        this.socialClass = (socialClass == null) ? SocialClass.INFERIOR_CLASS : socialClass;
    }

    // Jackson snake_case string
    public void setSocial_class(String raw) {
        this.socialClass = SocialClass.from(raw);
    }
}
