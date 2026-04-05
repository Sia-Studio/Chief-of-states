// file: src/main/java/fr/example/government/GovernmentService.java
package fr.example.government;

import fr.example.GameContext;
import fr.example.game.country.CountryRuntime;
import fr.example.gui.GuiContext;
import fr.example.title.TitleService;

import java.util.Locale;

/**
 * GovernmentService — API simple:
 * - lire le gouvernement du pays joueur
 * - valider
 * - injecter dans GuiContext (STRING only)
 *
 * IMPORTANT:
 * - Ne touche pas GuiManager / input / tabs
 * - Injecte seulement des strings
 */
public final class GovernmentService {

    private GovernmentService() {}

    // =================================================
    // GET / SET (player country)
    // =================================================

    public static GovernmentModel getPlayerGovernmentOrNull() {
        CountryRuntime c = GameContext.getPlayerCountryOrNull();
        if (c == null) return null;
        return getGovernmentOrNull(c);
    }

    /**
     * Récupération du gouvernement depuis CountryRuntime.
     */
    public static GovernmentModel getGovernmentOrNull(CountryRuntime country) {
        if (country == null) return null;

        RepresentationType rep = safeRep(country);
        ExecutiveSystemType exec = safeExec(country);
        SuffrageType suf = safeSuf(country);
        PartySystemType ps = safePs(country);

        if (rep == null || exec == null || suf == null || ps == null) return null;
        return new GovernmentModel(rep, exec, suf, ps);
    }

    /**
     * Changer le gouvernement (4 statuts) avec validation.
     * Retourne true si appliqué.
     */
    public static boolean setGovernment(CountryRuntime country, GovernmentModel model) {
        if (country == null || model == null) return false;

        String err = model.validate();
        if (err != null) {
            System.out.println("[GOV][SET][REJECT] " + err + " model=" + model);
            return false;
        }

        country.setGovernmentRepresentation(model.getRepresentation());
        country.setGovernmentExecutive(model.getExecutive());
        country.setGovernmentSuffrage(model.getSuffrage());
        country.setGovernmentPartySystem(model.getPartySystem());

        System.out.println("[GOV][SET][OK] " + model);
        return true;
    }

    // =================================================
    // TITLE RESOLUTION
    // =================================================

    public static String resolveGovernmentNameKey(CountryRuntime country) {
        GovernmentModel gov = getGovernmentOrNull(country);
        if (gov == null) {
            return "&gov.unknown";
        }

        String custom = TitleService.resolveGovernmentLocKey(country, gov);
        if (custom != null && !custom.isBlank()) {
            return custom;
        }

        return gov.buildGovernmentNameKey();
    }

    // =================================================
    // GUI INJECTION
    // =================================================

    /**
     * Injecte dans GuiContext (STRING only).
     *
     * Keys:
     * - policy.gov.rep
     * - policy.gov.exec
     * - policy.gov.suffrage
     * - policy.gov.party_system
     * - policy.gov.name
     * - policy.gov.law_access
     */
    public static void injectForPolicyGui() {

        CountryRuntime player = GameContext.getPlayerCountryOrNull();
        GovernmentModel gov = getGovernmentOrNull(player);

        if (gov == null) {
            GuiContext.set(GovernmentKeys.POLICY_GOV_REP, "unknown");
            GuiContext.set(GovernmentKeys.POLICY_GOV_EXEC, "unknown");
            GuiContext.set(GovernmentKeys.POLICY_GOV_SUFFRAGE, "unknown");
            GuiContext.set(GovernmentKeys.POLICY_GOV_PARTY_SYSTEM, "unknown");
            GuiContext.set(GovernmentKeys.POLICY_GOV_NAME, "&gov.unknown");
            GuiContext.set(GovernmentKeys.POLICY_GOV_LAW_ACCESS, "unknown");
            return;
        }

        String repId = toId(gov.getRepresentation());
        String execId = toId(gov.getExecutive());
        String suffrageId = toId(gov.getSuffrage());
        String partySystemId = toId(gov.getPartySystem());
        String lawAccessId = toId(gov.getLawAccessMode());

        GuiContext.set(GovernmentKeys.POLICY_GOV_REP, repId);
        GuiContext.set(GovernmentKeys.POLICY_GOV_EXEC, execId);
        GuiContext.set(GovernmentKeys.POLICY_GOV_SUFFRAGE, suffrageId);
        GuiContext.set(GovernmentKeys.POLICY_GOV_PARTY_SYSTEM, partySystemId);
        GuiContext.set(GovernmentKeys.POLICY_GOV_NAME, resolveGovernmentNameKey(player));
        GuiContext.set(GovernmentKeys.POLICY_GOV_LAW_ACCESS, lawAccessId);
    }

    // =================================================
    // Helpers safe reads (évite crash si non initialisé)
    // =================================================

    private static RepresentationType safeRep(CountryRuntime c) {
        try { return c.getGovernmentRepresentation(); }
        catch (Throwable t) { return null; }
    }

    private static ExecutiveSystemType safeExec(CountryRuntime c) {
        try { return c.getGovernmentExecutive(); }
        catch (Throwable t) { return null; }
    }

    private static SuffrageType safeSuf(CountryRuntime c) {
        try { return c.getGovernmentSuffrage(); }
        catch (Throwable t) { return null; }
    }

    private static PartySystemType safePs(CountryRuntime c) {
        try { return c.getGovernmentPartySystem(); }
        catch (Throwable t) { return null; }
    }

    private static String toId(Enum<?> e) {
        return e == null ? "unknown" : e.name().toLowerCase(Locale.ROOT);
    }
}