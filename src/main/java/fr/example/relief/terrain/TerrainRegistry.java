package fr.example.relief.terrain;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public final class TerrainRegistry {

    private final Map<Integer, TerrainType> byRgb = new HashMap<>();

    public void register(TerrainType type) {
        if (type == null) return;
        byRgb.put(type.rgbKey(), type);
    }

    public TerrainType getByRgb(int r, int g, int b) {
        int key = ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
        return byRgb.get(key);
    }

    public TerrainType getByKey(int rgbKey) {
        return byRgb.get(rgbKey & 0xFFFFFF);
    }

    public boolean isEmpty() {
        return byRgb.isEmpty();
    }

    public int size() {
        return byRgb.size();
    }

    public Collection<TerrainType> getAll() {
        return Collections.unmodifiableCollection(byRgb.values());
    }

    public Set<String> collectUniqueTextureNames() {
        LinkedHashSet<String> names = new LinkedHashSet<>();
        for (TerrainType type : byRgb.values()) {
            if (type == null) continue;
            String tex = type.getTexture();
            if (tex == null || tex.isBlank()) continue;
            names.add(tex.trim());
        }
        return names;
    }

    public void clearAtlasIndices() {
        for (TerrainType type : byRgb.values()) {
            if (type != null) {
                type.setAtlasIndex(-1);
            }
        }
    }

    public void applyAtlasIndices(Map<String, Integer> textureToIndex) {
        if (textureToIndex == null || textureToIndex.isEmpty()) {
            clearAtlasIndices();
            return;
        }

        for (TerrainType type : byRgb.values()) {
            if (type == null) continue;
            Integer idx = textureToIndex.get(type.getTexture());
            type.setAtlasIndex(idx != null ? idx : -1);
        }
    }

    public static TerrainRegistry load(String csvPath) {
        TerrainRegistry registry = new TerrainRegistry();

        File f = new File(csvPath);
        if (!f.exists()) {
            System.err.println("[TERRAIN] csv missing: " + csvPath);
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
                if (parts.length < 4) {
                    System.err.println("[TERRAIN] invalid line " + lineNo + ": " + line);
                    continue;
                }

                try {
                    int r = Integer.parseInt(parts[0].trim());
                    int g = Integer.parseInt(parts[1].trim());
                    int b = Integer.parseInt(parts[2].trim());
                    String texture = parts[3].trim();

                    registry.register(new TerrainType(r, g, b, texture));
                } catch (Exception e) {
                    System.err.println("[TERRAIN] parse failed line " + lineNo + ": " + line);
                }
            }

            System.out.println("[TERRAIN] registry loaded entries=" + registry.size());
        } catch (Exception e) {
            System.err.println("[TERRAIN] registry load failed: " + e.getMessage());
            e.printStackTrace();
        }

        return registry;
    }
}