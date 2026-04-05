// file: src/main/java/fr/example/title/ResolvedTitleSet.java
package fr.example.title;

public final class ResolvedTitleSet {

    private final String governmentLocKey;
    private final String representationTitleLocKey;
    private final String executiveTitleLocKey;

    public ResolvedTitleSet(
            String governmentLocKey,
            String representationTitleLocKey,
            String executiveTitleLocKey
    ) {
        this.governmentLocKey = governmentLocKey;
        this.representationTitleLocKey = representationTitleLocKey;
        this.executiveTitleLocKey = executiveTitleLocKey;
    }

    public String getGovernmentLocKey() {
        return governmentLocKey;
    }

    public String getRepresentationTitleLocKey() {
        return representationTitleLocKey;
    }

    public String getExecutiveTitleLocKey() {
        return executiveTitleLocKey;
    }

    public boolean isEmpty() {
        return isBlank(governmentLocKey)
                && isBlank(representationTitleLocKey)
                && isBlank(executiveTitleLocKey);
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}