package fr.example.map.terrain;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;

public final class TerrainColorLoader {

    private TerrainColorLoader() {}

    public static TerrainColorRegistry load(String csvPath) {
        TerrainColorRegistry registry = new TerrainColorRegistry();

        File f = new File(csvPath);
        if (!f.exists()) {
            System.err.println("[TERRAIN] terrain.csv missing: " + csvPath);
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
                    continue; // header
                }

                String[] parts = line.split(";");
                if (parts.length < 4) {
                    System.err.println("[TERRAIN] invalid csv line " + lineNo + ": " + line);
                    continue;
                }

                try {
                    int r = Integer.parseInt(parts[0].trim());
                    int g = Integer.parseInt(parts[1].trim());
                    int b = Integer.parseInt(parts[2].trim());
                    String texture = parts[3].trim();

                    TerrainColorDef def = new TerrainColorDef(r, g, b, texture);
                    registry.register(def);
                } catch (Exception e) {
                    System.err.println("[TERRAIN] failed parse line " + lineNo + ": " + line);
                }
            }

            System.out.println("[TERRAIN] loaded terrain.csv defs=" + registry.size());
        } catch (Exception e) {
            System.err.println("[TERRAIN] load failed: " + e.getMessage());
            e.printStackTrace();
        }

        return registry;
    }
}