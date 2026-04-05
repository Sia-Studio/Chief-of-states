// file: src/main/java/fr/example/game/country/CountryRuntime.java
package fr.example.game.country;

import com.fasterxml.jackson.databind.JsonNode;
import fr.example.buildings.construction.ConstructionPipelineService;
import fr.example.characters.CharacterData;
import fr.example.characters.CharacterRoleKeys;
import fr.example.conditions.context.PartyContext;
import fr.example.economy.CountryEconomy;
import fr.example.economy.ResourceType;
import fr.example.economy.modifier.ModifierContainer;
import fr.example.game.state.StateRuntime;
import fr.example.government.ExecutiveSystemType;
import fr.example.government.PartySystemType;
import fr.example.government.RepresentationType;
import fr.example.government.SuffrageType;
import fr.example.gui.nationalprojects.NationalProjectsRuntime;
import fr.example.ideology.Ideology;
import fr.example.laws.LawEnactmentService;
import fr.example.laws.national.NationalLawContainer;
import fr.example.map.country.CountryData;
import fr.example.ministry.MinistryCabinet;
import fr.example.nationalsituation.NationalSituationContainer;
import java.util.LinkedHashSet;
import java.util.Set;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CountryRuntime {

    private final CountryData data;
    private Ideology ideology;

    private final JsonNode sourceJson;

    private final CountryEconomy economy = new CountryEconomy();
    private final ModifierContainer modifiers = new ModifierContainer();
    private final List<StateRuntime> states = new ArrayList<>();

    private final PartyContext partyContext = new PartyContext();

    private CharacterData president;
    private CharacterData primeMinister;

    // =========================
    // ACTIVE TITLES (runtime)
    // =========================
    private final LinkedHashSet<String> activeTitleIds = new LinkedHashSet<>();

    // =================================================
    // ✅ RÔLES INSTITUTIONNELS RUNTIME
    // Source de vérité runtime pilotée par les lois
    // advisor = toujours actif (géré dans hasInstitutionRole)
    // =================================================
    private final Map<String, Boolean> institutionRoles = new LinkedHashMap<>();

    // =========================
    // COALITION
    // =========================
    private String activeCoalitionId;
    private final List<String> coalitionMemberPartyIds = new ArrayList<>();

    // =========================
    // ✅ ACTIVE LAWS (PAR PAYS)
    // =========================
    private final Map<String, String> activeLawBySlot = new LinkedHashMap<>();

    // =========================
    // ADVISORS (slots)
    // =========================
    private final List<String> advisorSlots = new ArrayList<>();

    // =========================
    // MINISTRIES (cabinet)
    // =========================
    private MinistryCabinet ministryCabinet;

    // =========================
    // NATIONAL SITUATIONS
    // =========================
    private final NationalSituationContainer nationalSituations =
            new NationalSituationContainer();

    // =========================
    // ✅ NATIONAL LAWS (spirits-like)
    // =========================
    private final NationalLawContainer nationalLaws =
            new NationalLawContainer();

    // =========================
    // ✅ NATIONAL PROJECTS RUNTIME
    // =========================
    private final NationalProjectsRuntime nationalProjectsRuntime =
            new NationalProjectsRuntime();

    // =========================
    // ACTIVE TITLES API
    // =========================
    public List<String> getActiveTitleIdsInAddOrder() {
        return List.copyOf(activeTitleIds);
    }

    public Set<String> getActiveTitleIds() {
        return Collections.unmodifiableSet(activeTitleIds);
    }

    public boolean hasActiveTitleId(String titleId) {
        if (titleId == null || titleId.isBlank()) return false;
        return activeTitleIds.contains(titleId.trim());
    }

    public void addActiveTitleId(String titleId) {
        if (titleId == null || titleId.isBlank()) return;

        String id = titleId.trim();

        // refresh récence : si déjà présent, on le retire puis on le remet
        activeTitleIds.remove(id);
        activeTitleIds.add(id);
    }

    public void removeActiveTitleId(String titleId) {
        if (titleId == null || titleId.isBlank()) return;
        activeTitleIds.remove(titleId.trim());
    }

    public void clearActiveTitles() {
        activeTitleIds.clear();
    }

    public CountryRuntime(
            CountryData data,
            Ideology ideology,
            JsonNode sourceJson
    ) {
        this.data = data;
        this.ideology = ideology;
        this.sourceJson = sourceJson;

        ensureAdvisorSlotSize(4);
    }

    // =========================
    // POLITICS
    // =========================
    public PartyContext getPartyContext() { return partyContext; }
    public JsonNode getSourceJson() { return sourceJson; }

    // =========================
    // ✅ ACTIVE LAWS API
    // =========================
    public void setActiveLawId(String slotId, String lawId) {
        if (slotId == null || slotId.isBlank()) return;
        if (lawId == null || lawId.isBlank()) {
            activeLawBySlot.remove(slotId);
            return;
        }
        activeLawBySlot.put(slotId, lawId);
    }

    public String getActiveLawId(String slotId) {
        if (slotId == null || slotId.isBlank()) return null;
        return activeLawBySlot.get(slotId);
    }

    public boolean hasActiveLaw(String slotId) {
        return getActiveLawId(slotId) != null;
    }

    public Map<String, String> getActiveLawIds() {
        return Collections.unmodifiableMap(activeLawBySlot);
    }

    // =========================
    // ✅ INSTITUTION ROLES API
    // =========================
    public boolean hasInstitutionRole(String role) {
        if (role == null || role.isBlank()) return false;

        if (CharacterRoleKeys.ADVISOR.equals(role)) {
            return true;
        }

        return Boolean.TRUE.equals(institutionRoles.get(role));
    }

    public void setInstitutionRole(String role, boolean enabled) {
        if (role == null || role.isBlank()) return;

        // advisor est toujours actif, on ignore toute tentative de désactivation
        if (CharacterRoleKeys.ADVISOR.equals(role)) {
            institutionRoles.put(CharacterRoleKeys.ADVISOR, Boolean.TRUE);
            return;
        }

        institutionRoles.put(role, enabled);
    }

    public void clearRepresentationInstitutionRoles() {
        for (String role : CharacterRoleKeys.REPRESENTATION_ROLES) {
            institutionRoles.put(role, Boolean.FALSE);
        }
    }

    public void clearExecutiveInstitutionRoles() {
        for (String role : CharacterRoleKeys.EXECUTIVE_ROLES) {
            institutionRoles.put(role, Boolean.FALSE);
        }
    }

    public Map<String, Boolean> getInstitutionRoles() {
        Map<String, Boolean> out = new LinkedHashMap<>(institutionRoles);
        out.put(CharacterRoleKeys.ADVISOR, Boolean.TRUE);
        return Collections.unmodifiableMap(out);
    }

    // =========================
    // STATES
    // =========================
    public void addState(StateRuntime state) { states.add(state); }
    public List<StateRuntime> getStates() { return List.copyOf(states); }

    // =========================
    // EXECUTIF / HOLDERS LEGACY
    // =========================
    public CharacterData getPresident() { return president; }
    public void setPresident(CharacterData president) { this.president = president; }

    public CharacterData getPrimeMinister() { return primeMinister; }
    public void setPrimeMinister(CharacterData primeMinister) { this.primeMinister = primeMinister; }

    // =========================
    // MINISTRIES API
    // =========================
    public MinistryCabinet getMinistryCabinet() { return ministryCabinet; }
    public void setMinistryCabinet(MinistryCabinet ministryCabinet) { this.ministryCabinet = ministryCabinet; }

    // =========================
    // NATIONAL SITUATIONS API
    // =========================
    public NationalSituationContainer getNationalSituations() { return nationalSituations; }

    // =========================
    // ✅ NATIONAL LAWS API
    // =========================
    public NationalLawContainer getNationalLaws() { return nationalLaws; }

    // =========================
    // ✅ NATIONAL PROJECTS API
    // =========================
    public NationalProjectsRuntime getNationalProjectsRuntime() { return nationalProjectsRuntime; }

    // =========================
    // ✅ GOVERNMENT (4 statuts)
    // =========================
    private RepresentationType governmentRepresentation = RepresentationType.REPUBLIC;
    private ExecutiveSystemType governmentExecutive = ExecutiveSystemType.PARLIAMENTARY;
    private SuffrageType governmentSuffrage = SuffrageType.DIRECT;
    private PartySystemType governmentPartySystem = PartySystemType.MULTI_PARTY;

    public RepresentationType getGovernmentRepresentation() { return governmentRepresentation; }
    public ExecutiveSystemType getGovernmentExecutive() { return governmentExecutive; }
    public SuffrageType getGovernmentSuffrage() { return governmentSuffrage; }
    public PartySystemType getGovernmentPartySystem() { return governmentPartySystem; }

    public void setGovernmentRepresentation(RepresentationType v) {
        if (v != null) governmentRepresentation = v;
    }

    public void setGovernmentExecutive(ExecutiveSystemType v) {
        if (v != null) governmentExecutive = v;
    }

    public void setGovernmentSuffrage(SuffrageType v) {
        if (v != null) governmentSuffrage = v;
    }

    public void setGovernmentPartySystem(PartySystemType v) {
        if (v != null) governmentPartySystem = v;
    }

    public String getActiveCoalitionId() {
        return activeCoalitionId;
    }

    public void setActiveCoalitionId(String activeCoalitionId) {
        this.activeCoalitionId = activeCoalitionId;
    }

    public void clearCoalition() {
        this.activeCoalitionId = null;
        this.coalitionMemberPartyIds.clear();
    }

    public List<String> getCoalitionMemberPartyIds() {
        return Collections.unmodifiableList(coalitionMemberPartyIds);
    }

    public boolean isPartyInCoalition(String partyId) {
        if (partyId == null || partyId.isBlank()) return false;
        return coalitionMemberPartyIds.contains(partyId);
    }

    public void addCoalitionMember(String partyId) {
        if (partyId == null || partyId.isBlank()) return;
        if (!coalitionMemberPartyIds.contains(partyId)) {
            coalitionMemberPartyIds.add(partyId);
        }
    }

    public void removeCoalitionMember(String partyId) {
        if (partyId == null || partyId.isBlank()) return;
        coalitionMemberPartyIds.remove(partyId);
    }

    public void setCoalitionMembers(List<String> partyIds) {
        coalitionMemberPartyIds.clear();

        if (partyIds == null) return;

        for (String id : partyIds) {
            if (id == null || id.isBlank()) continue;
            if (!coalitionMemberPartyIds.contains(id)) {
                coalitionMemberPartyIds.add(id);
            }
        }
    }

    private String rulingPartyId;

    public String getRulingPartyId() {
        return rulingPartyId;
    }

    public void setRulingPartyId(String rulingPartyId) {
        this.rulingPartyId = rulingPartyId;
    }

    // =========================
    // ADVISORS API
    // =========================
    public int getAdvisorSlotCount() { return advisorSlots.size(); }

    public List<String> getRecruitedAdvisorIds() {
        List<String> ids = new ArrayList<>();
        for (String s : advisorSlots) {
            if (s != null && !s.isBlank()) ids.add(s);
        }
        return Collections.unmodifiableList(ids);
    }

    public void assignAdvisorToSlot(int slotIndex, String characterId) {
        if (slotIndex < 0) slotIndex = 0;
        ensureAdvisorSlotSize(slotIndex + 1);
        advisorSlots.set(slotIndex, characterId);
    }

    public String getAdvisorPortraitForSlot(int slotIndex) {
        if (slotIndex < 0 || slotIndex >= advisorSlots.size()) return null;
        String id = advisorSlots.get(slotIndex);
        if (id == null || id.isBlank()) return null;

        return fr.example.characters.CharacterRegistry.getById(id) != null
                ? fr.example.characters.CharacterRegistry.getById(id).getPortraitTexture()
                : null;
    }

    private void ensureAdvisorSlotSize(int size) {
        while (advisorSlots.size() < size) advisorSlots.add(null);
    }

    // =========================
    // ✅ TICK JOUR
    // =========================
    public void tickDay() {

        System.out.println("[DAY] tickDay country=" + getId());

        ConstructionPipelineService.tickDay(this);

        try {
            nationalProjectsRuntime.tickDay(this);
        } catch (Throwable t) {
            System.err.println("[NPROJECTS][RUNTIME] tickDay error country=" + getId() + " : " + t);
        }

        long industryProxy =
                fr.example.economy.production.ProductionService.tickDay(this);

        economy.set(ResourceType.INDUSTRY, industryProxy);

        for (StateRuntime s : states) s.tickDay();

        economy.tick(modifiers);

        LawEnactmentService.tickDay(this);

        economy.add(ResourceType.POLITICAL_INFLUENCE, 1);
        economy.add(ResourceType.ADMIN_POINTS, 1);
    }

    // =========================
    // GETTERS CORE
    // =========================
    public CountryData getData() { return data; }
    public String getName() { return data.getName(); }
    public String getId() { return data.getId(); }
    public Ideology getIdeology() { return ideology; }
    public CountryEconomy getEconomy() { return economy; }
    public ModifierContainer getModifiers() { return modifiers; }
}