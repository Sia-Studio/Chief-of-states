// file: src/main/java/fr/example/map/vector/VectorShapeRegistry.java
package fr.example.map.vector;

import java.io.Serializable;
import java.util.*;

/**
 * Registry runtime des shapes vectorielles.
 *
 * - cantonShapes : 1 shape par canton
 * - stateShapes  : 0..n shapes par state (état potentiellement discontinu)
 */
public final class VectorShapeRegistry implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Map<Integer, VectorShape> cantonShapes = new LinkedHashMap<>();
    private final Map<String, List<VectorShape>> stateShapes = new LinkedHashMap<>();

    public void clear() {
        cantonShapes.clear();
        stateShapes.clear();
    }

    public void putCantonShape(int cantonId, VectorShape shape) {
        if (cantonId <= 0 || shape == null || !shape.isValid()) return;
        cantonShapes.put(cantonId, shape);
    }

    public VectorShape getCantonShape(int cantonId) {
        return cantonShapes.get(cantonId);
    }

    public Map<Integer, VectorShape> getCantonShapes() {
        return Collections.unmodifiableMap(cantonShapes);
    }

    public void putStateShapes(String stateId, List<VectorShape> shapes) {
        if (stateId == null || stateId.isBlank() || shapes == null) return;

        List<VectorShape> filtered = new ArrayList<>();
        for (VectorShape s : shapes) {
            if (s != null && s.isValid()) filtered.add(s);
        }
        stateShapes.put(stateId, filtered);
    }

    public List<VectorShape> getStateShapes(String stateId) {
        List<VectorShape> list = stateShapes.get(stateId);
        return list != null ? Collections.unmodifiableList(list) : Collections.emptyList();
    }

    public Map<String, List<VectorShape>> getAllStateShapes() {
        return Collections.unmodifiableMap(stateShapes);
    }
}