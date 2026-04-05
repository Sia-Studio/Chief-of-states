package fr.example.ideology;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

public class IdeologyLoader {

    private static final ObjectMapper mapper = new ObjectMapper();

    public static List<Ideology> loadIdeologies() throws Exception {

        List<Ideology> allIdeologies = new ArrayList<>();

        // -------------------------------------------------------
        // Filesystem : resources_ldn/ideologies
        // -------------------------------------------------------
        Path ideologiesDir = Paths.get("resources_ldn", "ideologies");

        if (!Files.isDirectory(ideologiesDir)) {
            throw new IllegalStateException(
                    "❌ Dossier ideologies introuvable : " +
                            ideologiesDir.toAbsolutePath()
            );
        }

        // -------------------------------------------------------
        // Parcours des fichiers JSON
        // -------------------------------------------------------
        try (Stream<Path> files = Files.list(ideologiesDir)) {

            files
                    .filter(p -> p.toString().endsWith(".json"))
                    .forEach(path -> {
                        try {
                            List<Ideology> loaded = mapper.readValue(
                                    path.toFile(),
                                    new TypeReference<List<Ideology>>() {}
                            );
                            allIdeologies.addAll(loaded);
                        } catch (Exception e) {
                            throw new RuntimeException(
                                    "❌ Erreur lecture : " + path.toAbsolutePath(),
                                    e
                            );
                        }
                    });
        }

        return allIdeologies;
    }
}
