// file: src/main/java/fr/example/conditions/AtomicConditionNode.java
package fr.example.conditions;

import fr.example.game.country.CountryRuntime;
import fr.example.laws.national.NationalLawContainer;
import fr.example.laws.national.NationalLawData;

import java.util.List;

public class AtomicConditionNode implements ConditionNode {

    private final String key;
    private final String value;

    public AtomicConditionNode(String key, String value) {
        this.key = key;
        this.value = value;
    }

    @Override
    public boolean evaluate(ConditionContext ctx) {

        switch (key) {

            // =====================
            // TOUJOURS VRAI / FAUX
            // =====================
            case "always":
                return "yes".equalsIgnoreCase(value);

            // =====================
            // CONTEXTE POLITIQUE
            // =====================
            case "id_country":
                return value != null && value.equals(
                        ctx.political().getCountryId()
                );

            case "is_party":
                return value != null && value.equals(
                        ctx.political().getRulingParty()
                );

            case "is_ideology":
                return value != null && value.equals(
                        ctx.political().getIdeology()
                );

            // =====================
            // GOUVERNEMENT
            // =====================
            case "government_representation":
                return ctx.political().getGovernmentRepresentation() != null
                        && value != null
                        && value.equalsIgnoreCase(ctx.political().getGovernmentRepresentation().name());

            case "government_executive":
                return ctx.political().getGovernmentExecutive() != null
                        && value != null
                        && value.equalsIgnoreCase(ctx.political().getGovernmentExecutive().name());

            case "government_suffrage":
                return ctx.political().getGovernmentSuffrage() != null
                        && value != null
                        && value.equalsIgnoreCase(ctx.political().getGovernmentSuffrage().name());

            case "government_party_system":
                return ctx.political().getGovernmentPartySystem() != null
                        && value != null
                        && value.equalsIgnoreCase(ctx.political().getGovernmentPartySystem().name());

            // =====================
            // LOIS
            // =====================
            case "has_law":
                return evaluateHasLaw(ctx, value);

            case "has_national_law":
                return evaluateHasNationalLaw(ctx, value);

            // =====================
            // PERSONNAGES
            // =====================
            case "is_character":
                return value != null && ctx.characters().hasCharacter(value);

            // =====================
            // INTERACTIONS GUI
            // =====================
            case "on_click_on_button":
                return value != null && ctx.input().wasButtonClicked(value);

            case "on_click_on_flag":
                return ctx.input().wasFlagClicked();

            case "on_click_state":
                return ctx.input().wasStateClicked();

            default:
                return false;
        }
    }

    private boolean evaluateHasLaw(ConditionContext ctx, String rawValue) {
        if (ctx == null || rawValue == null || rawValue.isBlank()) return false;

        CountryRuntime country = ctx.getCountryRuntime();
        if (country == null) return false;

        String raw = rawValue.trim();

        // Format conseillé : slotId:lawId
        int sep = raw.indexOf(':');
        if (sep > 0 && sep < raw.length() - 1) {
            String slotId = raw.substring(0, sep).trim();
            String lawId = raw.substring(sep + 1).trim();

            if (slotId.isEmpty() || lawId.isEmpty()) return false;

            String active = country.getActiveLawId(slotId);
            return active != null && lawId.equalsIgnoreCase(active);
        }

        // Fallback : recherche dans toutes les lois actives
        for (String activeLawId : country.getActiveLawIds().values()) {
            if (activeLawId != null && raw.equalsIgnoreCase(activeLawId)) {
                return true;
            }
        }

        return false;
    }

    private boolean evaluateHasNationalLaw(ConditionContext ctx, String rawValue) {
        if (ctx == null || rawValue == null || rawValue.isBlank()) return false;

        CountryRuntime country = ctx.getCountryRuntime();
        if (country == null) return false;

        NationalLawContainer nationalLaws = country.getNationalLaws();
        if (nationalLaws == null) return false;

        List<NationalLawData> actives = nationalLaws.getActiveList();
        if (actives == null || actives.isEmpty()) return false;

        String wanted = rawValue.trim();

        for (NationalLawData law : actives) {
            if (law == null) continue;

            String id = law.getId();
            if (id != null && wanted.equalsIgnoreCase(id.trim())) {
                return true;
            }
        }

        return false;
    }
}