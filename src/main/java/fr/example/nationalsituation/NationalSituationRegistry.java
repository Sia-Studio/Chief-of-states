package fr.example.nationalsituation;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public final class NationalSituationRegistry {

    private static final Path ROOT =
            Paths.get("resources_ldn", "national_situations");

    private static final Map<String, NationalSituationData> byId =
            new HashMap<>();

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private NationalSituationRegistry() {}

    public static void loadAll() {
        byId.clear();

        if (!Files.exists(ROOT)) {
            System.err.println("[NATIONAL_SITUATION] Folder missing: " + ROOT.toAbsolutePath());
            return;
        }

        try (DirectoryStream<Path> ds = Files.newDirectoryStream(ROOT, "*.json")) {

            int count = 0;
            for (Path p : ds) {
                try {
                    NationalSituationData d =
                            MAPPER.readValue(p.toFile(), NationalSituationData.class);

                    if (d.getId() == null || d.getId().isBlank()) {
                        System.err.println("[NATIONAL_SITUATION] Missing id in " + p.getFileName());
                        continue;
                    }
                    byId.put(d.getId(), d);
                    count++;
                } catch (Exception e) {
                    System.err.println("[NATIONAL_SITUATION] Failed to load: " + p.getFileName());
                    e.printStackTrace();
                }
            }

            System.out.println("[NATIONAL_SITUATION] Loaded " + count + " situations");

        } catch (IOException e) {
            System.err.println("[NATIONAL_SITUATION] Failed to scan folder: " + ROOT.toAbsolutePath());
            e.printStackTrace();
        }

        System.out.println("[NATIONAL_SITUATION] ids=" + byId.keySet());

    }

    public static NationalSituationData get(String id) {
        return byId.get(id);
    }

    public static Collection<NationalSituationData> all() {
        return Collections.unmodifiableCollection(byId.values());
    }
}
