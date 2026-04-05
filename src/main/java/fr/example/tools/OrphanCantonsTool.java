// file: src/main/java/fr/example/tools/OrphanCantonsTool.java
package fr.example.tools;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.nio.file.*;
import java.util.HashSet;
import java.util.Set;

public final class OrphanCantonsTool {

    private static final Path STATES_DIR =
            Paths.get("resources_ldn", "map", "states");

    private static final Path CANTON_CSV =
            Paths.get("resources_ldn", "map", "cantons", "cantons.csv");

    private static final ObjectMapper MAPPER =
            new ObjectMapper();

    private OrphanCantonsTool() {}

    public static void main(String[] args) {

        System.out.println("========================================");
        System.out.println(" ORPHAN CANTONS TOOL (FIXED)");
        System.out.println("========================================");

        try {
            run();
        } catch (Throwable t) {
            System.err.println("[ORPHAN_TOOL] ERROR: " + t);
            t.printStackTrace();
        }

        System.out.println("========================================");
        System.out.println(" DONE ");
        System.out.println("========================================");
    }

    public static void run() throws Exception {

        // =========================
        // 1️⃣ CANTONS RÉELS
        // =========================
        Set<Integer> realCantons = loadCantonsFromCsv();

        System.out.println("[ORPHAN_TOOL] real cantons = " + realCantons.size());

        // =========================
        // 2️⃣ CANTONS UTILISÉS
        // =========================
        Set<Integer> cantonsInStates = new HashSet<>();

        try (var stream = Files.walk(STATES_DIR)) {

            stream
                    .filter(p -> p.toString().endsWith(".json"))
                    .forEach(p -> readStateFile(p, cantonsInStates));
        }

        System.out.println("[ORPHAN_TOOL] cantons in states = " + cantonsInStates.size());

        // =========================
        // 3️⃣ ORPHANS = RÉELS - STATES
        // =========================
        Set<Integer> orphans = new HashSet<>(realCantons);
        orphans.removeAll(cantonsInStates);

        System.out.println("[ORPHAN_TOOL] total orphans = " + orphans.size());

        writeFile(orphans);
    }

    // =================================================
    // LOAD CSV
    // =================================================
    private static Set<Integer> loadCantonsFromCsv() {

        Set<Integer> out = new HashSet<>();

        try (BufferedReader br = new BufferedReader(new FileReader(CANTON_CSV.toFile()))) {

            String line;

            while ((line = br.readLine()) != null) {

                line = line.trim();
                if (line.isEmpty()) continue;
                if (line.startsWith("id")) continue; // header

                String[] parts = line.split(";");
                if (parts.length < 1) continue;

                try {
                    int id = Integer.parseInt(parts[0]);
                    out.add(id);
                } catch (Exception ignored) {}
            }

        } catch (Exception e) {
            System.err.println("[ORPHAN_TOOL] failed to read CSV: " + e);
        }

        return out;
    }

    // =================================================
    // READ STATES
    // =================================================
    private static void readStateFile(Path path, Set<Integer> out) {

        try {
            JsonNode root = MAPPER.readTree(path.toFile());

            JsonNode cantons = root.get("cantons");
            if (cantons == null || !cantons.isArray()) return;

            for (JsonNode n : cantons) {
                if (n.isInt()) {
                    out.add(n.asInt());
                }
            }

        } catch (Exception e) {
            System.err.println("[ORPHAN_TOOL] failed file: " + path + " err=" + e);
        }
    }

    // =================================================
    // WRITE
    // =================================================
    private static void writeFile(Set<Integer> orphans) {

        String path = "resources_ldn/zzz_tools/orphan_cantons.txt";

        try (PrintWriter out = new PrintWriter(new FileWriter(path))) {

            int count = 0;

            for (int c : orphans) {
                out.print(c + " ");
                count++;

                if (count % 10 == 0) {
                    out.println();
                }
            }

            System.out.println("[ORPHAN_TOOL] file written: " + path);

        } catch (Exception e) {
            System.err.println("[ORPHAN_TOOL] write failed: " + e);
        }
    }
}