package fr.example.map;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.example.map.country.CountryData;

import javax.swing.*;
import java.io.File;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Chargeur des States (robuste, rétro-compatible).
 *
 * Garanties :
 *  - Ne casse pas les anciens JSON
 *  - Ignore les champs inconnus
 *  - N’utilise PAS max_slot / population pour les oceans
 *  - Compatible outils + runtime
 */
public final class StateLoader {

    private static final String STATES_DIR =
            "resources_ldn/map/states/";

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(
                    DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES,
                    false
            );

    private StateLoader() {}

    // =================================================
    // API PUBLIQUE (inchangée)
    // =================================================

    /** Version sans drapeaux (outils internes) */
    public static Map<String, State> loadAllStates() throws Exception {
        return loadAllStates(Collections.emptyMap());
    }

    /** Version principale avec drapeaux */
    public static Map<String, State> loadAllStates(
            Map<String, CountryData> countries
    ) throws Exception {

        Map<String, State> states = new LinkedHashMap<>();

        File folder = new File(STATES_DIR);
        File[] files = folder.listFiles(
                (d, n) -> n.endsWith(".json")
        );

        if (files == null) {
            return states;
        }

        for (File file : files) {
            State state = loadSingleState(file, countries);
            if (state != null) {
                states.put(state.getId(), state);
            }
        }

        return states;
    }

    // =================================================
    // CHARGEMENT UNITAIRE (DEFENSIF)
    // =================================================

    private static boolean isWaterType(String t) {
        if (t == null) return false;
        String s = t.trim().toLowerCase(java.util.Locale.ROOT);
        return "ocean".equals(s) || "lake".equals(s);
    }

    private static State loadSingleState(
            File file,
            Map<String, CountryData> countries
    ) {

        try {
            // -------------------------
            // Lecture JSON brute
            // -------------------------
            JsonNode root = MAPPER.readTree(file);

            String type = root.path("type").asText("land");

            // -------------------------
            // Désérialisation State
            // -------------------------
            State state = MAPPER.treeToValue(root, State.class);

            // -------------------------
            // Sécurité ocean
            // -------------------------
            if (isWaterType(type)) {
                sanitizeOceanState(state);
            }

            // -------------------------
            // Drapeau propriétaire
            // -------------------------
            if (countries != null && state.getOwner() != null) {
                CountryData cd = countries.get(state.getOwner());
                if (cd != null) {
                    ImageIcon flag = cd.getFlagIcon();
                    state.setOwnerFlag(flag);
                }
            }

            return state;

        } catch (Exception e) {
            System.err.println(
                    "❌ Erreur chargement state : " + file.getName()
            );
            e.printStackTrace();
            return null;
        }
    }

    // =================================================
    // PROTECTION MÉTIER
    // =================================================

    /**
     * Garantit qu’un state ocean ne transporte
     * aucune donnée socio-économique exploitable.
     */
    private static void sanitizeOceanState(State state) {

        // Ces setters doivent exister OU être no-op
        // S’ils n’existent pas → aucun impact
        try {
            state.setMaxSlot(0);
        } catch (Exception ignored) {}

        try {
            state.setPopulation(0);
        } catch (Exception ignored) {}
    }
}
