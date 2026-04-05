package fr.example.map.terrain;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public final class TerrainColorRegistry {

    private final Map<Integer, TerrainColorDef> byRgb = new HashMap<>();

    public void register(TerrainColorDef def) {
        if (def == null) return;
        byRgb.put(def.rgbKey(), def);
    }

    public TerrainColorDef getByRgb(int r, int g, int b) {
        return byRgb.get(((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF));
    }

    public TerrainColorDef getByRgbKey(int rgbKey) {
        return byRgb.get(rgbKey & 0xFFFFFF);
    }

    public boolean isEmpty() {
        return byRgb.isEmpty();
    }

    public Collection<TerrainColorDef> getAll() {
        return Collections.unmodifiableCollection(byRgb.values());
    }

    public int size() {
        return byRgb.size();
    }
}