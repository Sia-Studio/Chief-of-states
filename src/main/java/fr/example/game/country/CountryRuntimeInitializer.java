// file: src/main/java/fr/example/game/country/CountryRuntimeInitializer.java
package fr.example.game.country;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.example.characters.CharacterData;
import fr.example.characters.CharacterRegistry;
import fr.example.conditions.context.PartyContext;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * CountryRuntimeInitializer (CRI)
 *
 * 🔒 RESPONSABILITÉS :
 * - binding des dirigeants (président / PM)
 * - chargement POLITIQUE depuis le JSON pays
 *
 * ✅ FIX :
 * - Guard global par countryId pour éviter double-init.
 */
public final class CountryRuntimeInitializer {

    private static final Path COUNTRIES_ROOT =
            Paths.get("resources_ldn", "countries");

    private static final ObjectMapper JSON =
            new ObjectMapper();

    // ✅ guard : init déjà effectué
    private static final Set<String> INIT_DONE =
            ConcurrentHashMap.newKeySet();

    private CountryRuntimeInitializer() {}

    public static boolean isInitialized(String countryId) {
        if (countryId == null) return false;
        return INIT_DONE.contains(countryId.trim());
    }

    // =================================================
    // ✅ init complet d’un runtime pays (idempotent)
    // =================================================
    public static void initForCountry(CountryRuntime runtime) {

        if (runtime == null) return;

        String countryId = runtime.getId();
        if (countryId == null || countryId.isBlank()) return;
        countryId = countryId.trim();

        if (INIT_DONE.contains(countryId)) {
            return;
        }

        JsonNode countryJson = loadCountryJson(countryId);
        if (countryJson == null) {
            System.err.println("[CRI] Missing country json for " + countryId);
            return;
        }

        // ✅ 1) assurer persos (on-demand)
        ensureCountryCharacters(countryId);

        // ✅ 2) politique + bind exécutif
        initPolitics(runtime, countryJson);

        // ✅ mark success
        INIT_DONE.add(countryId);
    }

    private static JsonNode loadCountryJson(String countryId) {

        try {
            Path p = COUNTRIES_ROOT.resolve(countryId + ".json");
            if (!Files.exists(p)) return null;

            return JSON.readTree(p.toFile());

        } catch (Exception e) {
            System.err.println("[CRI] Failed to read country json for " + countryId + " : " + e);
            return null;
        }
    }

    /**
     * On-demand init des personnages pour un pays non-joueur.
     * Reflection-safe.
     */
    private static void ensureCountryCharacters(String countryId) {

        try {
            CharacterData pres = CharacterRegistry.getSingleForRole(countryId, "president");
            CharacterData pm   = CharacterRegistry.getSingleForRole(countryId, "pm");
            if (pres != null || pm != null) return;
        } catch (Throwable ignored) {}

        try {
            Class<?> svc = Class.forName("fr.example.characters.CharacterAssignmentService");

            for (Method m : svc.getMethods()) {
                if (!m.getName().equals("initForCountry")) continue;

                Class<?>[] pt = m.getParameterTypes();
                if (pt.length == 1 && pt[0] == String.class) {
                    m.invoke(null, countryId);
                    return;
                }
            }

            for (Method m : svc.getMethods()) {
                if (!m.getName().equals("generateGeneric")) continue;
                Class<?>[] pt = m.getParameterTypes();
                if (pt.length == 1 && pt[0] == String.class) {
                    m.invoke(null, countryId);
                    return;
                }
            }

        } catch (Throwable ignored) {
            // si ça échoue : leaders resteront null => GUI vide
        }
    }

    // =================================================
    // INIT POLITICS (API EXISTANTE)
    // =================================================
    public static void initPolitics(
            CountryRuntime runtime,
            JsonNode sourceJson
    ) {

        if (runtime == null) {
            throw new IllegalArgumentException(
                    "CountryRuntimeInitializer.initPolitics: runtime null"
            );
        }

        if (sourceJson == null) {
            throw new IllegalArgumentException(
                    "CountryRuntimeInitializer.initPolitics: sourceJson null"
            );
        }

        String countryId = runtime.getId();

        CharacterData president =
                CharacterRegistry.getSingleForRole(
                        countryId,
                        "president"
                );

        CharacterData primeMinister =
                CharacterRegistry.getSingleForRole(
                        countryId,
                        "pm"
                );

        runtime.setPresident(president);
        runtime.setPrimeMinister(primeMinister);

        PartyContext ctx = runtime.getPartyContext();
        ctx.reset();

        JsonNode politics = sourceJson.get("politics");
        if (politics != null && politics.isObject()) {

            JsonNode pops = politics.get("parties_popularities");
            if (pops != null && pops.isObject()) {
                pops.fields().forEachRemaining(e -> {
                    ctx.setPartyPopularity(
                            e.getKey(),
                            e.getValue().asInt(0)
                    );
                });
            }

            JsonNode illegal = politics.get("illegal_parties");
            if (illegal != null && illegal.isArray()) {
                for (JsonNode n : illegal) {
                    ctx.setLegal(n.asText(), false);
                }
            }

            JsonNode legal = politics.get("legal_parties");
            if (legal != null && legal.isArray()) {
                for (JsonNode n : legal) {
                    ctx.setLegal(n.asText(), true);
                }
            }
        }

        System.out.println(
                "[CRI] Executif bound for " + countryId
                        + " | president="
                        + (president != null ? president.getName() : "null")
                        + " | pm="
                        + (primeMinister != null ? primeMinister.getName() : "null")
        );

        System.out.println(
                "[CRI] Politics loaded for " + countryId
                        + " -> " + ctx
        );
    }
}
