package fr.example.tools;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 🔧 ProjectSourceDumper
 *
 * OUTIL D'ANALYSE / DEBUG :
 * - Parcourt récursivement le projet
 * - Collecte toutes les classes .java
 * - Réécrit leur contenu dans plusieurs fichiers TXT (chunks)
 *
 * Objectif : pouvoir copier/coller dans ChatGPT sans dépasser la limite,
 *            et sans couper une classe en deux.
 *
 * ⚠️ Aucun impact runtime
 * ⚠️ Ne modifie aucune classe
 * ⚠️ À lancer MANUELLEMENT (main)
 */
public final class ProjectSourceDumper {

    /** Racine du code source */
    private static final Path SOURCE_ROOT =
            Paths.get("src", "main", "java");

    /** Dossier de sortie */
    private static final Path OUTPUT_DIR =
            Paths.get("analysis");

    /** Préfixe des fichiers dump */
    private static final String OUTPUT_PREFIX =
            "project_sources_dump_";

    /** Suffixe des fichiers dump */
    private static final String OUTPUT_SUFFIX =
            ".txt";

    /**
     * Limite de caractères par fichier (approx).
     * Ajuste selon ta limite ChatGPT / ton confort de copier-coller.
     *
     * Exemple : 140_000 à 180_000 marche souvent bien.
     */
    private static final int MAX_CHARS_PER_FILE = 140_000;

    /** Ligne de séparation standard */
    private static final String SEP =
            "=================================================\n";

    private ProjectSourceDumper() {}

    // =================================================
    // ENTRY POINT
    // =================================================
    public static void main(String[] args) {

        System.out.println("[DUMPER] Starting source dump (chunked)...");
        System.out.println("[DUMPER] Source root : " + SOURCE_ROOT.toAbsolutePath());
        System.out.println("[DUMPER] Output dir  : " + OUTPUT_DIR.toAbsolutePath());
        System.out.println("[DUMPER] Max chars/file : " + MAX_CHARS_PER_FILE);

        try {
            DumpStats stats = dumpAllJavaSourcesChunked();
            System.out.println("[DUMPER] ✔ Dump completed successfully");
            System.out.println("[DUMPER] Files written : " + stats.filesWritten);
            System.out.println("[DUMPER] Java files     : " + stats.javaFiles);
            System.out.println("[DUMPER] Total chars    : " + stats.totalChars);
        } catch (Exception e) {
            System.err.println("[DUMPER] ❌ Dump failed");
            e.printStackTrace();
        }
    }

    // =================================================
    // CORE LOGIC (CHUNKED)
    // =================================================
    private static DumpStats dumpAllJavaSourcesChunked() throws IOException {

        if (!Files.exists(SOURCE_ROOT)) {
            throw new IllegalStateException(
                    "Source root not found: " + SOURCE_ROOT.toAbsolutePath()
            );
        }

        // Crée le dossier analysis si absent
        Files.createDirectories(OUTPUT_DIR);

        List<Path> javaFiles;
        try (Stream<Path> stream = Files.walk(SOURCE_ROOT)) {
            javaFiles = stream
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".java"))
                    .sorted()
                    .collect(Collectors.toList());
        }

        if (javaFiles.isEmpty()) {
            System.out.println("[DUMPER] No .java files found.");
            return new DumpStats();
        }

        int chunkIndex = 1;
        int currentChars = 0;

        BufferedWriter writer = null;

        DumpStats stats = new DumpStats();
        stats.javaFiles = javaFiles.size();

        for (Path file : javaFiles) {

            // Construire le bloc complet pour CE fichier (header + contenu)
            String block = buildFileBlock(file);
            int blockLen = block.length();

            // Si aucun writer encore ouvert -> ouvrir chunk 1
            if (writer == null) {
                Path out = outputFileFor(chunkIndex);
                writer = openWriter(out);
                stats.filesWritten++;
                currentChars = 0;
                System.out.println("[DUMPER] Writing : " + out.toAbsolutePath());
            }

            // Si ce bloc ne rentre plus dans le chunk courant -> nouveau chunk
            // MAIS : on ne coupe jamais un bloc/classe.
            if (currentChars > 0 && (currentChars + blockLen) > MAX_CHARS_PER_FILE) {
                closeQuietly(writer);
                writer = null;

                chunkIndex++;
                Path out = outputFileFor(chunkIndex);
                writer = openWriter(out);
                stats.filesWritten++;
                currentChars = 0;
                System.out.println("[DUMPER] Writing : " + out.toAbsolutePath());
            }

            // Cas extrême : une seule classe dépasse MAX_CHARS_PER_FILE.
            // On l'écrit quand même entière dans un chunk dédié.
            if (blockLen > MAX_CHARS_PER_FILE) {
                System.out.println("[DUMPER][WARN] One file block exceeds MAX_CHARS_PER_FILE (" +
                        blockLen + " chars) : " + SOURCE_ROOT.relativize(file));
                // Si le chunk courant a déjà du contenu, on met ce gros bloc dans un nouveau chunk dédié
                if (currentChars > 0) {
                    closeQuietly(writer);
                    writer = null;

                    chunkIndex++;
                    Path out = outputFileFor(chunkIndex);
                    writer = openWriter(out);
                    stats.filesWritten++;
                    currentChars = 0;
                    System.out.println("[DUMPER] Writing (oversize) : " + out.toAbsolutePath());
                }
            }

            // Écrire le bloc entier
            writer.write(block);
            currentChars += blockLen;
            stats.totalChars += blockLen;
        }

        closeQuietly(writer);
        return stats;
    }

    // =================================================
    // BUILD ONE FILE BLOCK (HEADER + CONTENT)
    // =================================================
    private static String buildFileBlock(Path file) throws IOException {

        String relativePath = SOURCE_ROOT.relativize(file).toString();

        // Header + chemin
        StringBuilder sb = new StringBuilder(8_192);
        sb.append(SEP);
        sb.append("FILE : ").append(relativePath).append('\n');
        sb.append(SEP).append('\n');

        // Contenu
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        for (String line : lines) {
            sb.append(line).append('\n');
        }

        // Espacement
        sb.append('\n').append('\n');

        return sb.toString();
    }

    // =================================================
    // OUTPUT FILE NAME
    // =================================================
    private static Path outputFileFor(int chunkIndex) {
        // project_sources_dump_001.txt
        String name = OUTPUT_PREFIX
                + String.format(Locale.ROOT, "%03d", chunkIndex)
                + OUTPUT_SUFFIX;
        return OUTPUT_DIR.resolve(name);
    }

    private static BufferedWriter openWriter(Path out) throws IOException {
        return Files.newBufferedWriter(
                out,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING
        );
    }

    private static void closeQuietly(BufferedWriter w) {
        if (w == null) return;
        try {
            w.close();
        } catch (IOException ignored) {
        }
    }

    // =================================================
    // STATS (mutable, car on incrémente)
    // =================================================
    private static final class DumpStats {
        int filesWritten = 0;
        int javaFiles = 0;
        long totalChars = 0;
    }
}