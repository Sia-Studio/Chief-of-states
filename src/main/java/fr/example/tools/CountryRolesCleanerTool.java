package fr.example.tools;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.File;
import java.nio.file.Files;
import java.util.Iterator;

/**
 * TOOL — Nettoyage des rôles pays
 *
 * ✔ Supprime complètement le bloc "roles"
 * ✔ (Optionnel) Peut recréer un bloc minimal avec advisor obligatoire
 *
 * Usage :
 * → exécuter la classe
 */
public final class CountryRolesCleanerTool {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    // 🔧 CONFIG
    private static final boolean KEEP_ADVISOR_BLOCK = false; // ← mets true si tu veux garder { "advisor": "yes" }

    private static final String COUNTRIES_PATH = "resources_ldn/countries";

    public static void main(String[] args) {
        try {
            File folder = new File(COUNTRIES_PATH);

            if (!folder.exists()) {
                System.err.println("❌ Dossier introuvable : " + COUNTRIES_PATH);
                return;
            }

            File[] files = folder.listFiles((d, name) -> name.endsWith(".json"));
            if (files == null) return;

            int modified = 0;

            for (File file : files) {
                if (processFile(file)) {
                    modified++;
                }
            }

            System.out.println("✅ Nettoyage terminé. Fichiers modifiés : " + modified);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static boolean processFile(File file) {
        try {
            JsonNode root = MAPPER.readTree(file);

            if (!(root instanceof ObjectNode obj)) return false;

            boolean changed = false;

            // =================================================
            // 1. SUPPRESSION DU BLOC ROLES
            // =================================================
            if (obj.has("roles")) {
                obj.remove("roles");
                changed = true;

                System.out.println("[CLEAN] Removed roles from " + file.getName());
            }

            // =================================================
            // 2. OPTION : RECREER UN BLOC MINIMAL AVEC ADVISOR
            // =================================================
            if (KEEP_ADVISOR_BLOCK) {
                ObjectNode roles = MAPPER.createObjectNode();
                roles.put("advisor", "yes");

                obj.set("roles", roles);
                changed = true;

                System.out.println("[CLEAN] Added advisor role to " + file.getName());
            }

            // =================================================
            // 3. SAVE SI MODIFIÉ
            // =================================================
            if (changed) {
                String pretty = MAPPER.writerWithDefaultPrettyPrinter()
                        .writeValueAsString(obj);

                Files.writeString(file.toPath(), pretty);
            }

            return changed;

        } catch (Exception e) {
            System.err.println("❌ Erreur fichier : " + file.getName());
            e.printStackTrace();
            return false;
        }
    }
}