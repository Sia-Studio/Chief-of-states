// file: src/main/java/fr/example/map/rivers/RiverRegistry.java
package fr.example.map.rivers;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public final class RiverRegistry {

    private final Map<Integer, RiverDef> byRgb = new HashMap<>();

    public void register(RiverDef def) {
        if (def == null) return;
        byRgb.put(def.rgbKey(), def);
    }

    public RiverDef getByRgb(int r, int g, int b) {
        int key = ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
        return byRgb.get(key);
    }

    public RiverDef getByRgbKey(int rgbKey) {
        return byRgb.get(rgbKey & 0xFFFFFF);
    }

    public boolean isEmpty() {
        return byRgb.isEmpty();
    }

    public int size() {
        return byRgb.size();
    }

    public Collection<RiverDef> getAll() {
        return Collections.unmodifiableCollection(byRgb.values());
    }
}