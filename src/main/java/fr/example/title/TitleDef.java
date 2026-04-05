// file: src/main/java/fr/example/title/TitleDef.java
package fr.example.title;

import fr.example.conditions.ConditionContext;
import fr.example.conditions.ConditionNode;
import fr.example.game.country.CountryRuntime;
import fr.example.government.GovernmentModel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class TitleDef {

    private final String id;
    private final List<String> countryIds;

    private final String representation;
    private final String executive;
    private final String suffrage;
    private final String partySystem;

    private final String governmentLocKey;
    private final String representationTitleLocKey;
    private final String executiveTitleLocKey;

    private final boolean autoApply;
    private final int priority;
    private final ConditionNode conditions;

    public TitleDef(
            String id,
            List<String> countryIds,
            String representation,
            String executive,
            String suffrage,
            String partySystem,
            String governmentLocKey,
            String representationTitleLocKey,
            String executiveTitleLocKey,
            boolean autoApply,
            int priority,
            ConditionNode conditions
    ) {
        this.id = safe(id);
        this.countryIds = countryIds == null
                ? List.of()
                : Collections.unmodifiableList(new ArrayList<>(countryIds));

        this.representation = normalize(representation);
        this.executive = normalize(executive);
        this.suffrage = normalize(suffrage);
        this.partySystem = normalize(partySystem);

        this.governmentLocKey = safe(governmentLocKey);
        this.representationTitleLocKey = safe(representationTitleLocKey);
        this.executiveTitleLocKey = safe(executiveTitleLocKey);

        this.autoApply = autoApply;
        this.priority = priority;
        this.conditions = conditions;
    }

    public String getId() {
        return id;
    }

    public List<String> getCountryIds() {
        return countryIds;
    }

    public String getRepresentation() {
        return representation;
    }

    public String getExecutive() {
        return executive;
    }

    public String getSuffrage() {
        return suffrage;
    }

    public String getPartySystem() {
        return partySystem;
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

    public boolean isAutoApply() {
        return autoApply;
    }

    public int getPriority() {
        return priority;
    }

    public ConditionNode getConditions() {
        return conditions;
    }

    public boolean hasGovernmentLocKey() {
        return !governmentLocKey.isBlank();
    }

    public boolean hasRepresentationTitleLocKey() {
        return !representationTitleLocKey.isBlank();
    }

    public boolean hasExecutiveTitleLocKey() {
        return !executiveTitleLocKey.isBlank();
    }

    public boolean matches(CountryRuntime country, GovernmentModel gov, ConditionContext ctx) {
        if (country == null || gov == null) return false;

        if (!matchesCountry(country)) return false;
        if (!matchesGovernment(gov)) return false;

        if (conditions != null) {
            return ctx != null && conditions.evaluate(ctx);
        }

        return true;
    }

    public int computeScore(CountryRuntime country, GovernmentModel gov) {
        int score = 0;

        if (country != null && !countryIds.isEmpty()) {
            for (String id : countryIds) {
                if (id != null && id.equalsIgnoreCase(country.getId())) {
                    score += 100;
                    break;
                }
            }
        }

        if (!representation.isBlank()) score += 10;
        if (!executive.isBlank()) score += 10;
        if (!suffrage.isBlank()) score += 5;
        if (!partySystem.isBlank()) score += 5;

        int providedLocKeys = 0;
        if (hasGovernmentLocKey()) providedLocKeys++;
        if (hasRepresentationTitleLocKey()) providedLocKeys++;
        if (hasExecutiveTitleLocKey()) providedLocKeys++;
        score += providedLocKeys;

        return score;
    }

    private boolean matchesCountry(CountryRuntime country) {
        if (countryIds.isEmpty()) return true;
        if (country == null || country.getId() == null || country.getId().isBlank()) return false;

        for (String id : countryIds) {
            if (id != null && id.equalsIgnoreCase(country.getId())) {
                return true;
            }
        }
        return false;
    }

    private boolean matchesGovernment(GovernmentModel gov) {
        if (gov == null) return false;

        if (!representation.isBlank()
                && !representation.equalsIgnoreCase(id(gov.getRepresentation()))) {
            return false;
        }

        if (!executive.isBlank()
                && !executive.equalsIgnoreCase(id(gov.getExecutive()))) {
            return false;
        }

        if (!suffrage.isBlank()
                && !suffrage.equalsIgnoreCase(id(gov.getSuffrage()))) {
            return false;
        }

        if (!partySystem.isBlank()
                && !partySystem.equalsIgnoreCase(id(gov.getPartySystem()))) {
            return false;
        }

        return true;
    }

    private static String id(Enum<?> e) {
        return e == null ? "" : e.name().toLowerCase(Locale.ROOT);
    }

    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }

    private static String normalize(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
    }
}