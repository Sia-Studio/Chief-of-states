// file: src/main/java/fr/example/characters/portrait/PortraitService.java
package fr.example.characters.portrait;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.example.culture.CultureData;
import fr.example.culture.CultureService;

import java.io.File;
import java.util.*;

/**
 * PortraitService
 *
 * Source: resources_ldn/portraits.json
 *
 * ✅ Nouveau format:
 * - graphical_civilian_culture
 * - graphical_military_culture
 *
 * ✅ Compat legacy:
 * - "culture" => traité comme graphical_civilian_culture
 */
public final class PortraitService {

    private static final String PORTRAITS_FILE = "resources_ldn/portraits.json";

    private static final List<PortraitDef> ALL = new ArrayList<>();
    private static boolean loaded = false;

    private static final Random RNG = new Random();

    private PortraitService() {}

    // =================================================
    // LOAD
    // =================================================
    public static void loadAll() {
        if (loaded) return;

        File f = new File(PORTRAITS_FILE);
        if (!f.exists()) {
            throw new IllegalStateException("portraits.json introuvable: " + PORTRAITS_FILE);
        }

        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(f);
            JsonNode arr = root.get("portraits");
            if (arr == null || !arr.isArray()) {
                throw new IllegalStateException("portraits.json: node 'portraits' manquant/invalid");
            }

            for (JsonNode n : arr) {
                PortraitDef d = readOne(n);
                if (d != null) ALL.add(d);
            }

            loaded = true;

        } catch (Exception e) {
            throw new RuntimeException("Erreur chargement portraits.json", e);
        }
    }

    private static PortraitDef readOne(JsonNode n) {

        if (n == null || !n.isObject()) return null;

        String id = n.path("id").asText("");
        String path = n.path("path").asText("");
        String gender = n.path("gender").asText("MALE");
        int ageMin = n.path("age_min").asInt(0);
        int ageMax = n.path("age_max").asInt(200);

        // ✅ NEW
        String civ = n.path("graphical_civilian_culture").asText("");

        // ✅ legacy fallback: "culture" => "graphical_civilian_culture"
        if (civ.isBlank()) {
            civ = n.path("culture").asText("");
        }

        // ✅ NEW (optionnel)
        String mil = n.path("graphical_military_culture").asText("");

        if (id.isBlank() || path.isBlank()) return null;

        return new PortraitDef(id, path, gender, ageMin, ageMax, civ, mil);
    }

    // =================================================
    // PICK (PUBLIC API)
    // =================================================

    /**
     * ✅ Civils: PM / President / Advisors / Party leader
     */
    public static String pickCascadeCivilian(String gender, int age, String graphicalCivilianCultureId) {
        if (!loaded) loadAll();
        return pickCascadeInternal(gender, age, graphicalCivilianCultureId, true);
    }

    /**
     * ✅ Militaires (futur mécanisme)
     */
    public static String pickCascadeMilitary(String gender, int age, String graphicalMilitaryCultureId) {
        if (!loaded) loadAll();
        return pickCascadeInternal(gender, age, graphicalMilitaryCultureId, false);
    }

    /**
     * ✅ Legacy: on garde le nom existant si ton projet l’utilise déjà
     * => traité comme CIVIL
     */
    public static String pickCascade(String gender, int age, String cultureOrGfxCivil) {
        return pickCascadeCivilian(gender, age, cultureOrGfxCivil);
    }

    // =================================================
    // INTERNALS
    // =================================================
    private static String pickCascadeInternal(
            String gender,
            int age,
            String gfxCultureId,
            boolean civilian
    ) {
        if (gfxCultureId == null || gfxCultureId.isBlank()) {
            gfxCultureId = CultureService.GENERIC_CULTURE_ID;
        }

        // ✅ cascade sur l'id reçu (qui doit être une culture existante)
        List<CultureData> chain = CultureService.resolveCascade(gfxCultureId);

        for (CultureData c : chain) {
            String cid = c.getId();
            List<PortraitDef> pool = filterPool(gender, age, cid, civilian);
            if (!pool.isEmpty()) {
                PortraitDef pick = pool.get(RNG.nextInt(pool.size()));
                return pick.path();
            }
        }

        // fallback final
        return null;
    }

    private static List<PortraitDef> filterPool(
            String gender,
            int age,
            String cultureId,
            boolean civilian
    ) {
        List<PortraitDef> list = new ArrayList<>();

        String g = (gender == null) ? "" : gender.trim();

        for (PortraitDef d : ALL) {
            if (!genderMatches(d.gender(), g)) continue;
            if (age < d.ageMin() || age > d.ageMax()) continue;

            if (civilian) {
                if (cultureId.equalsIgnoreCase(d.graphicalCivilianCulture())) {
                    list.add(d);
                }
            } else {
                if (cultureId.equalsIgnoreCase(d.graphicalMilitaryCulture())) {
                    list.add(d);
                }
            }
        }

        return list;
    }

    private static boolean genderMatches(String defGender, String g) {
        if (defGender == null || defGender.isBlank()) return true;
        if (g == null) return true;
        return defGender.equalsIgnoreCase(g);
    }

    // =================================================
    // DATA
    // =================================================
    public record PortraitDef(
            String id,
            String path,
            String gender,
            int ageMin,
            int ageMax,
            String graphicalCivilianCulture,
            String graphicalMilitaryCulture
    ) {}
}