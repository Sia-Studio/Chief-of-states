// file: src/main/java/fr/example/map/rivers/RiverCsvLoader.java
package fr.example.map.rivers;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;

public final class RiverCsvLoader {

    private RiverCsvLoader() {}

    public static RiverRegistry load(String csvPath) {
        RiverRegistry registry = new RiverRegistry();

        File f = new File(csvPath);
        if (!f.exists()) {
            System.err.println("[RIVERS] csv missing: " + csvPath);
            return registry;
        }

        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line;
            int lineNo = 0;

            while ((line = br.readLine()) != null) {
                lineNo++;

                line = line.trim();
                if (line.isEmpty()) continue;
                if (line.startsWith("#")) continue;

                String lower = line.toLowerCase();
                if (lower.startsWith("r;g;b;")) {
                    continue;
                }

                String[] parts = line.split(";");
                if (parts.length < 7) {
                    System.err.println("[RIVERS] invalid csv line " + lineNo + ": " + line);
                    continue;
                }

                try {
                    int r = Integer.parseInt(parts[0].trim());
                    int g = Integer.parseInt(parts[1].trim());
                    int b = Integer.parseInt(parts[2].trim());

                    String id = parts[3].trim();
                    String displayName = parts[4].trim();

                    float colorLevel = Float.parseFloat(parts[5].trim());
                    float depthLevel = Float.parseFloat(parts[6].trim());

                    RiverDef def = new RiverDef(
                            r, g, b,
                            id,
                            displayName,
                            colorLevel,
                            depthLevel
                    );

                    registry.register(def);
                } catch (Exception e) {
                    System.err.println("[RIVERS] parse failed line " + lineNo + ": " + line);
                }
            }

            System.out.println("[RIVERS] registry loaded entries=" + registry.size());
        } catch (Exception e) {
            System.err.println("[RIVERS] csv load failed: " + e.getMessage());
            e.printStackTrace();
        }

        return registry;
    }
}