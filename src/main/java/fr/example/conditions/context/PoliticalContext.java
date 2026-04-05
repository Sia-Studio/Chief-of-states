// file: src/main/java/fr/example/conditions/context/PoliticalContext.java
package fr.example.conditions.context;

import fr.example.government.ExecutiveSystemType;
import fr.example.government.PartySystemType;
import fr.example.government.RepresentationType;
import fr.example.government.SuffrageType;

/**
 * Contexte politique utilisé par les conditions.
 *
 * ✅ Ajouts: gouvernement (4 statuts)
 */
public class PoliticalContext {

    private String countryId;
    private String rulingParty;
    private String ideology;
    private boolean atWar;

    // =========================
    // ✅ GOVERNMENT (4 statuts)
    // =========================
    private RepresentationType governmentRepresentation;
    private ExecutiveSystemType governmentExecutive;
    private SuffrageType governmentSuffrage;
    private PartySystemType governmentPartySystem;

    // =========================
    // SETTERS
    // =========================

    public void setCountryId(String countryId) {
        this.countryId = countryId;
    }

    public void setRulingParty(String rulingParty) {
        this.rulingParty = rulingParty;
    }

    public void setIdeology(String ideology) {
        this.ideology = ideology;
    }

    public void setAtWar(boolean atWar) {
        this.atWar = atWar;
    }

    // ✅ Government setters
    public void setGovernmentRepresentation(RepresentationType v) {
        this.governmentRepresentation = v;
    }

    public void setGovernmentExecutive(ExecutiveSystemType v) {
        this.governmentExecutive = v;
    }

    public void setGovernmentSuffrage(SuffrageType v) {
        this.governmentSuffrage = v;
    }

    public void setGovernmentPartySystem(PartySystemType v) {
        this.governmentPartySystem = v;
    }

    // =========================
    // GETTERS
    // =========================

    public String getCountryId() {
        return countryId;
    }

    public String getRulingParty() {
        return rulingParty;
    }

    public String getIdeology() {
        return ideology;
    }

    public boolean isAtWar() {
        return atWar;
    }

    // ✅ Government getters
    public RepresentationType getGovernmentRepresentation() {
        return governmentRepresentation;
    }

    public ExecutiveSystemType getGovernmentExecutive() {
        return governmentExecutive;
    }

    public SuffrageType getGovernmentSuffrage() {
        return governmentSuffrage;
    }

    public PartySystemType getGovernmentPartySystem() {
        return governmentPartySystem;
    }

    // =========================
    // RESET
    // =========================

    public void reset() {
        countryId = null;
        rulingParty = null;
        ideology = null;
        atWar = false;

        governmentRepresentation = null;
        governmentExecutive = null;
        governmentSuffrage = null;
        governmentPartySystem = null;
    }
}