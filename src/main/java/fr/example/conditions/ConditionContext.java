// file: src/main/java/fr/example/conditions/ConditionContext.java
package fr.example.conditions;

import fr.example.conditions.context.CharacterContext;
import fr.example.conditions.context.InputContext;
import fr.example.conditions.context.PartyContext;
import fr.example.conditions.context.PoliticalContext;
import fr.example.game.country.CountryRuntime;
import fr.example.government.ExecutiveSystemType;
import fr.example.government.PartySystemType;
import fr.example.government.RepresentationType;
import fr.example.government.SuffrageType;

/**
 * Contexte global d’évaluation des conditions.
 *
 * ✅ Utilisé par:
 * - Laws
 * - Decisions
 * - National projects
 * - Events
 * - Titles
 */
public class ConditionContext {

    private final PoliticalContext political = new PoliticalContext();
    private final PartyContext parties = new PartyContext();
    private final CharacterContext characters = new CharacterContext();
    private final InputContext input = new InputContext();

    // ✅ runtime pays courant (utile pour has_law, titres, etc.)
    private CountryRuntime countryRuntime;

    // =========================
    // SUB-CONTEXTS
    // =========================

    public PoliticalContext political() {
        return political;
    }

    public PartyContext parties() {
        return parties;
    }

    public CharacterContext characters() {
        return characters;
    }

    public InputContext input() {
        return input;
    }

    // =========================
    // COUNTRY RUNTIME
    // =========================

    public CountryRuntime getCountryRuntime() {
        return countryRuntime;
    }

    public void setCountryRuntime(CountryRuntime countryRuntime) {
        this.countryRuntime = countryRuntime;
    }

    // =========================
    // RESET
    // =========================

    public void resetAll() {
        political.reset();
        parties.reset();
        characters.reset();
        input.reset();
        countryRuntime = null;
    }

    public void resetInputs() {
        input.reset();
    }

    // =========================
    // COUNTRY BINDING (IMPORTANT)
    // =========================

    /**
     * Bind complet d’un pays dans le contexte.
     * À appeler AVANT l’évaluation des lois.
     */
    public void bindCountry(
            String countryId,
            String ideology,
            String rulingParty,
            boolean atWar
    ) {
        resetAll();

        if (countryId != null) {
            political.setCountryId(countryId);
        }

        if (ideology != null) {
            political.setIdeology(ideology);
        }

        if (rulingParty != null) {
            political.setRulingParty(rulingParty);
        }

        political.setAtWar(atWar);
    }

    /**
     * ✅ Overload: bind + gouvernement (4 statuts).
     * (ne casse pas les appels existants)
     */
    public void bindCountry(
            String countryId,
            String ideology,
            String rulingParty,
            boolean atWar,
            RepresentationType rep,
            ExecutiveSystemType exec,
            SuffrageType suf,
            PartySystemType partySystem
    ) {
        bindCountry(countryId, ideology, rulingParty, atWar);

        political.setGovernmentRepresentation(rep);
        political.setGovernmentExecutive(exec);
        political.setGovernmentSuffrage(suf);
        political.setGovernmentPartySystem(partySystem);
    }

    /**
     * ✅ Nouveau bind direct depuis CountryRuntime.
     * Pratique pour les Titles et tout système data-driven lié au pays runtime.
     */
    public void bindCountry(CountryRuntime country) {
        resetAll();
        this.countryRuntime = country;

        if (country == null) {
            return;
        }

        String ideologyId = null;
        try {
            if (country.getIdeology() != null) {
                ideologyId = country.getIdeology().getId();
            }
        } catch (Throwable ignored) {}

        bindCountry(
                country.getId(),
                ideologyId,
                country.getRulingPartyId(),
                false,
                country.getGovernmentRepresentation(),
                country.getGovernmentExecutive(),
                country.getGovernmentSuffrage(),
                country.getGovernmentPartySystem()
        );

        // bindCountry(...) a resetAll(), donc on remet le runtime après
        this.countryRuntime = country;
    }

    // =========================
    // SHORTCUTS (legacy)
    // =========================

    public void setCountryId(String id) {
        political.setCountryId(id);
    }

    public void setRulingParty(String partyId) {
        political.setRulingParty(partyId);
    }

    public void setIdeology(String ideology) {
        political.setIdeology(ideology);
    }

    public void setAtWar(boolean atWar) {
        political.setAtWar(atWar);
    }

    // ✅ Shortcuts Government (sans resetAll)
    public void setGovernmentRepresentation(RepresentationType v) {
        political.setGovernmentRepresentation(v);
    }

    public void setGovernmentExecutive(ExecutiveSystemType v) {
        political.setGovernmentExecutive(v);
    }

    public void setGovernmentSuffrage(SuffrageType v) {
        political.setGovernmentSuffrage(v);
    }

    public void setGovernmentPartySystem(PartySystemType v) {
        political.setGovernmentPartySystem(v);
    }
}