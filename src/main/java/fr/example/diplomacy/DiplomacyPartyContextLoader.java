// file: src/main/java/fr/example/diplomacy/DiplomacyPartyContextLoader.java
package fr.example.diplomacy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.example.conditions.context.PartyContext;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Charge un PartyContext "UI" depuis resources_ldn/countries/<ID>.json.
 *
 * ✅ But :
 * - Afficher % partis du pays ciblé (diplo) même si aucun CountryRuntime n'existe dans World.
 *
 * 🔒 Source unique : JSON du pays (bloc "politics")
 */

//DPCL
public final class DiplomacyPartyContextLoader {

    private static final Path COUNTRIES_ROOT =
            Paths.get("resources_ldn", "countries");

    private static final ObjectMapper JSON =
            new ObjectMapper();

    private DiplomacyPartyContextLoader() {}

    public static PartyContext loadForCountry(String countryId) {

        if (countryId == null || countryId.isBlank()) return null;

        JsonNode root = readCountryJson(countryId.trim());
        if (root == null) return null;

        PartyContext ctx = new PartyContext();
        ctx.reset();

        JsonNode politics = root.get("politics");
        if (politics == null || !politics.isObject()) {
            return ctx; // vide mais non-null
        }

        // popularities
        JsonNode pops = politics.get("parties_popularities");
        if (pops != null && pops.isObject()) {
            pops.fields().forEachRemaining(e -> {
                String pid = e.getKey();
                int v = e.getValue().asInt(0);
                if (pid != null && !pid.isBlank() && v > 0) {
                    ctx.setPartyPopularity(pid.trim(), v);
                }
            });
        }

        // illegal parties (priorité)
        JsonNode illegal = politics.get("illegal_parties");
        if (illegal != null && illegal.isArray()) {
            for (JsonNode n : illegal) {
                String pid = n.asText(null);
                if (pid != null && !pid.isBlank()) {
                    ctx.setLegal(pid.trim(), false);
                }
            }
        }

        // legal parties (optionnel)
        JsonNode legal = politics.get("legal_parties");
        if (legal != null && legal.isArray()) {
            for (JsonNode n : legal) {
                String pid = n.asText(null);
                if (pid != null && !pid.isBlank()) {
                    ctx.setLegal(pid.trim(), true);
                }
            }
        }

        return ctx;
    }

    private static JsonNode readCountryJson(String countryId) {

        try {
            Path p = COUNTRIES_ROOT.resolve(countryId + ".json");
            if (!Files.exists(p)) {
                System.err.println("[DIPLO][POLITICS] Missing: " + p);
                return null;
            }
            return JSON.readTree(p.toFile());

        } catch (Exception e) {
            System.err.println("[DIPLO][POLITICS] Failed to read " + countryId + " : " + e);
            return null;
        }
    }
}
